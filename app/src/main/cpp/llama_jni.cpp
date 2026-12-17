#include <jni.h>
#include <atomic>
#include <algorithm>
#include <string>
#include <cstring>
#include <vector>
#include "llama.h"

struct Engine { llama_model * model = nullptr; llama_context * ctx = nullptr; std::atomic<bool> cancel{false}; };
static std::atomic<Engine *> active_engine{nullptr};

static void emit_utf8(JNIEnv * env, jobject listener, jmethodID method, std::string & pending) {
    std::vector<jchar> chars;
    size_t i = 0;
    while (i < pending.size()) {
        const auto c = static_cast<unsigned char>(pending[i]);
        uint32_t cp = 0;
        size_t count = 0;
        if (c < 0x80) { cp = c; count = 1; }
        else if ((c & 0xE0) == 0xC0) { cp = c & 0x1F; count = 2; }
        else if ((c & 0xF0) == 0xE0) { cp = c & 0x0F; count = 3; }
        else if ((c & 0xF8) == 0xF0) { cp = c & 0x07; count = 4; }
        else { chars.push_back(0xFFFD); ++i; continue; }
        if (i + count > pending.size()) break;
        bool valid = true;
        for (size_t j = 1; j < count; ++j) {
            auto d = static_cast<unsigned char>(pending[i + j]);
            if ((d & 0xC0) != 0x80) { valid = false; break; }
            cp = (cp << 6) | (d & 0x3F);
        }
        if (!valid || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) {
            chars.push_back(0xFFFD); ++i; continue;
        }
        if (cp <= 0xFFFF) chars.push_back(static_cast<jchar>(cp));
        else { cp -= 0x10000; chars.push_back(static_cast<jchar>(0xD800 + (cp >> 10))); chars.push_back(static_cast<jchar>(0xDC00 + (cp & 0x3FF))); }
        i += count;
    }
    if (!chars.empty()) {
        jstring text = env->NewString(chars.data(), static_cast<jsize>(chars.size()));
        if (text) { env->CallVoidMethod(listener, method, text); env->DeleteLocalRef(text); }
    }
    pending.erase(0, i);
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_example_bsstimer_ai_llm_LlamaCppEngineImpl_nativeInit(JNIEnv * env, jobject,
        jstring path, jint n_ctx, jint n_threads) {
    const char * chars = env->GetStringUTFChars(path, nullptr);
    auto * e = new Engine();
    auto mp = llama_model_default_params();
    e->model = llama_model_load_from_file(chars, mp);
    env->ReleaseStringUTFChars(path, chars);
    if (!e->model) { delete e; return 0; }
    auto cp = llama_context_default_params();
    cp.n_ctx = static_cast<uint32_t>(n_ctx);
    cp.n_threads = n_threads;
    cp.n_threads_batch = n_threads;
    e->ctx = llama_init_from_model(e->model, cp);
    if (!e->ctx) { llama_model_free(e->model); delete e; return 0; }
    active_engine.store(e);
    return reinterpret_cast<jlong>(e);
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_bsstimer_ai_llm_LlamaCppEngineImpl_nativeGenerateStream(JNIEnv * env, jobject,
        jlong handle, jstring prompt, jobject listener) {
    auto * e = reinterpret_cast<Engine *>(handle);
    if (!e || !e->ctx || !e->model) return;
    e->cancel = false;
    llama_memory_clear(llama_get_memory(e->ctx), true);
    const char * p = env->GetStringUTFChars(prompt, nullptr);
    if (!p) return;
    const auto * vocab = llama_model_get_vocab(e->model);
    const int required = -llama_tokenize(vocab, p, static_cast<int32_t>(strlen(p)), nullptr, 0, true, true);
    if (required <= 0) { env->ReleaseStringUTFChars(prompt, p); return; }
    const int n = std::min(required, static_cast<int>(llama_n_ctx(e->ctx)) - 32);
    std::vector<llama_token> tokens(n);
    std::vector<llama_token> all_tokens(required);
    llama_tokenize(vocab, p, static_cast<int32_t>(strlen(p)), all_tokens.data(), required, true, true);
    env->ReleaseStringUTFChars(prompt, p);
    if (n <= 0) return;
    if (required > n) all_tokens.erase(all_tokens.begin(), all_tokens.begin() + (required - n));
    tokens.assign(all_tokens.begin(), all_tokens.end());
    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    if (llama_decode(e->ctx, batch) != 0) return;
    auto * sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_greedy());
    jclass cls = env->GetObjectClass(listener);
    jmethodID on_token = env->GetMethodID(cls, "onToken", "(Ljava/lang/String;)V");
    std::string pending_utf8;
    llama_token token = llama_sampler_sample(sampler, e->ctx, -1);
    // Keep responses short on low-end phones; a long greedy run can monopolize the CPU for minutes.
    for (int step = 0; step < 32 && !e->cancel && !llama_vocab_is_eog(vocab, token); ++step) {
        char piece[256];
        int len = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, true);
        if (len > 0) {
            pending_utf8.append(piece, len);
            emit_utf8(env, listener, on_token, pending_utf8);
            if (env->ExceptionCheck()) { env->ExceptionClear(); break; }
        }
        batch = llama_batch_get_one(&token, 1);
        if (llama_decode(e->ctx, batch) != 0) break;
        token = llama_sampler_sample(sampler, e->ctx, -1);
    }
    if (!pending_utf8.empty()) { pending_utf8.append("\xEF\xBF\xBD"); emit_utf8(env, listener, on_token, pending_utf8); }
    llama_sampler_free(sampler);
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_bsstimer_ai_llm_LlamaCppEngineImpl_nativeCancel(JNIEnv *, jobject) {
    if (auto * e = active_engine.load()) e->cancel = true;
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_bsstimer_ai_llm_LlamaCppEngineImpl_nativeClose(JNIEnv *, jobject, jlong handle) {
    auto * e = reinterpret_cast<Engine *>(handle);
    if (!e) return;
    if (active_engine.load() == e) active_engine.store(nullptr);
    if (e->ctx) llama_free(e->ctx);
    if (e->model) llama_model_free(e->model);
    delete e;
}
