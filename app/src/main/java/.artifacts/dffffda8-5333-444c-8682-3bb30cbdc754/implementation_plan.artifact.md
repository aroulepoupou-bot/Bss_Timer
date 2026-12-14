# Implementation Plan — BSS AI Assistant Integration

Implement a custom on-device BSS AI Assistant in BSS Assistant, leveraging the user's provided knowledge base (`bss_knowledge_base.sqlite` placed in `assets/`) and strict behavioral guidelines (from `Bss ia data.docx`).

## Proposed Changes

### UI & Navigation
#### [MODIFY] [MainMenuScreen.kt](file:///C:/Users/aroul/AndroidStudioProjects/BssTimer/app/src/main/java/com/example/bsstimer/ui/MainMenuScreen.kt)
- Add a prominent card/button to access "BSS AI Assistant" right below the existing tool cards.

#### [NEW] [AiAssistantScreen.kt](file:///C:/Users/aroul/AndroidStudioProjects/BssTimer/app/src/main/java/com/example/bsstimer/ui/AiAssistantScreen.kt)
- Chat interface for free-form user questions, displaying conversation history and guided follow-up questions following the user's rules.

### Engine & ViewModel
#### [NEW] [BssAiEngine.kt](file:///C:/Users/aroul/AndroidStudioProjects/BssTimer/app/src/main/java/com/example/bsstimer/ai/BssAiEngine.kt)
- Rule-based and knowledge-guided response generator adhering strictly to `Bss ia data.docx` persona rules and querying local SQLite knowledge base without generating random/hallucinated data.

## Verification Plan

### Automated Tests
- Unit tests verifying AI responses for beginner progression, SSA comparison prompts, and Waxing Tool redirection.

### Manual Verification
- Deploy to device/emulator, navigate to BSS AI Assistant from Main Menu, and test interactive queries.
