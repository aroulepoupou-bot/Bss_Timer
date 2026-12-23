package com.example.bsstimer.util

import java.util.Locale

object LocalizationHelper {
    fun tr(key: String, lang: String, vararg args: Any?): String {
        val normalized = key.lowercase().trim()
        val template = UiCatalog.text(normalized, lang) ?: legacy(normalized, lang) ?: key
        if (args.isEmpty()) return template
        return try {
            String.format(Locale.US, template, *args)
        } catch (_: Exception) {
            template
        }
    }

    fun engineStatus(message: String, lang: String): String = UiCatalog.localizeEngineStatus(message, lang)

    private fun legacy(key: String, lang: String): String? {
        return when (key) {
            // Common
            "save" -> when (lang) { "fr" -> "Enregistrer"; "es" -> "Guardar"; "de" -> "Speichern"; "zh" -> "保存"; "pt" -> "Salvar"; else -> "Save" }
            "saved" -> when (lang) { "fr" -> "Enregistré"; "es" -> "Guardado"; "de" -> "Gespeichert"; "zh" -> "已保存"; "pt" -> "Salvo"; else -> "Saved" }
            "close" -> when (lang) { "fr" -> "Fermer"; "es" -> "Cerrar"; "de" -> "Schließen"; "zh" -> "关闭"; "pt" -> "Fechar"; else -> "Close" }
            "start" -> when (lang) { "fr" -> "Démarrer"; "es" -> "Iniciar"; "de" -> "Starten"; "zh" -> "开始"; "pt" -> "Iniciar"; else -> "Start" }
            "restart" -> when (lang) { "fr" -> "Redémarrer"; "es" -> "Reiniciar"; "de" -> "Neustarten"; "zh" -> "重新开始"; "pt" -> "Reiniciar"; else -> "Restart" }
            "reset" -> when (lang) { "fr" -> "Réinitialiser"; "es" -> "Restablecer"; "de" -> "Zurücksetzen"; "zh" -> "重置"; "pt" -> "Redefinir"; else -> "Reset" }
            "ready" -> when (lang) { "fr" -> "Prêt"; "es" -> "Listo"; "de" -> "Bereit"; "zh" -> "就绪"; "pt" -> "Pronto"; else -> "Ready" }
            "disabled" -> when (lang) { "fr" -> "Désactivé"; "es" -> "Desactivado"; "de" -> "Deaktiviert"; "zh" -> "已禁用"; "pt" -> "Desativado"; else -> "Disabled" }
            "active" -> when (lang) { "fr" -> "Actif"; "es" -> "Activo"; "de" -> "Aktiv"; "zh" -> "进行中"; "pt" -> "Ativo"; else -> "Active" }
            "pin to dashboard" -> when (lang) { "fr" -> "Épingler au tableau de bord"; "es" -> "Fijar en el panel"; "de" -> "An Dashboard anheften"; "zh" -> "固定到仪表板"; "pt" -> "Fixar no painel"; else -> "Pin to Dashboard" }
            "pinned to dashboard" -> when (lang) { "fr" -> "Épinglé au tableau de bord"; "es" -> "Fijado en el panel"; "de" -> "Angeheftet"; "zh" -> "已固定到仪表板"; "pt" -> "Fixado no painel"; else -> "Pinned to Dashboard" }
            "base duration:" -> when (lang) { "fr" -> "Durée de base : "; "es" -> "Duración base: "; "de" -> "Basisdauer: "; "zh" -> "基础时长："; "pt" -> "Duração base: "; else -> "Base duration: " }
            "base_duration" -> when (lang) { "fr" -> "Durée de base : %s"; "es" -> "Duración base: %s"; "de" -> "Basisdauer: %s"; "zh" -> "基础时长：%s"; "pt" -> "Duração base: %s"; else -> "Base duration: %s" }
            "duration_respawn" -> when (lang) { "fr" -> "Durée : %s (-%d%% respawn)"; "es" -> "Duración: %s (-%d%% reaparición)"; "de" -> "Dauer: %s (-%d%% Respawn)"; "zh" -> "时长：%s（缩短 %d%%）"; "pt" -> "Duração: %s (-%d%% respawn)"; else -> "Duration: %s (-%d%% respawn)" }
            "duration:" -> when (lang) { "fr" -> "Durée : "; "es" -> "Duración: "; "de" -> "Dauer: "; "zh" -> "时长："; "pt" -> "Duração: "; else -> "Duration: " }

            // Sections & Modules
            "modules" -> when (lang) { "fr" -> "Modules"; "es" -> "Módulos"; "de" -> "Module"; "zh" -> "模块"; "pt" -> "Módulos"; else -> "Modules" }
            "configuration" -> when (lang) { "fr" -> "Configuration"; "es" -> "Configuración"; "de" -> "Konfiguration"; "zh" -> "配置"; "pt" -> "Configuração"; else -> "Configuration" }
            "pinned timers" -> when (lang) { "fr" -> "Minuteurs épinglés"; "es" -> "Temporizadores fijados"; "de" -> "Angeheftete Timer"; "zh" -> "置顶计时器"; "pt" -> "Timers fixados"; else -> "Pinned Timers" }
            "no_pinned_timers_hint" -> when (lang) {
                "fr" -> "Aucun minuteur épinglé. Appuyez sur ⭐ sur un minuteur pour l'épingler ici."
                "es" -> "Sin temporizadores fijados. Toca ⭐ en cualquier temporizador para fijarlo aquí."
                "de" -> "Noch keine angehefteten Timer. Tippe auf ⭐ bei einem Timer, um ihn anzugehen."
                "zh" -> "暂无置顶计时器。在任何计时器上点击 ⭐ 即可固定到此处。"
                "pt" -> "Nenhum timer fixado. Toque em ⭐ em qualquer timer para fixá-lo aqui."
                else -> "No pinned timers yet. Tap ⭐ on any timer to pin it here."
            }
            "wax rotations" -> when (lang) { "fr" -> "Rotations de cire"; "es" -> "Rotaciones de cera"; "de" -> "Wachs-Rotationen"; "zh" -> "蜡轮换"; "pt" -> "Rotações de cera"; else -> "Wax Rotations" }
            "endgame planters" -> when (lang) { "fr" -> "Planteurs Endgame"; "es" -> "Macetas Endgame"; "de" -> "Endgame Pflanzer"; "zh" -> "终极种植器"; "pt" -> "Plantadores Endgame"; else -> "Endgame Planters" }
            "field rotations" -> when (lang) { "fr" -> "Rotations de champs"; "es" -> "Rotaciones de campos"; "de" -> "Feld-Rotationen"; "zh" -> "场地轮换"; "pt" -> "Rotações de campo"; else -> "Field Rotations" }
            "seasonal cooldowns" -> when (lang) { "fr" -> "Recharges saisonnières"; "es" -> "Recharges de temporada"; "de" -> "Saisonale Abklingzeiten"; "zh" -> "季节性冷却"; "pt" -> "Cooldowns sazonais"; else -> "Seasonal Cooldowns" }
            "mob & boss cooldowns" -> when (lang) { "fr" -> "Recharges mobs & boss"; "es" -> "Tiempos de bosses y mobs"; "de" -> "Boss- & Mob-Abklingzeiten"; "zh" -> "怪物与首领冷却"; "pt" -> "Cooldowns de chefes e mobs"; else -> "Mob & Boss Cooldowns" }

            // Module Titles & Subtitles
            "planters" -> when (lang) { "fr" -> "Planteurs"; "es" -> "Macetas"; "de" -> "Pflanzer"; "zh" -> "种植器"; "pt" -> "Plantadores"; else -> "Planters" }
            "planters_sub" -> when (lang) { "fr" -> "Rotations Tourbillon & Caustique"; "es" -> "Rotaciones Remolino y Cáusticas"; "de" -> "Wirbel & Ätzende Rota"; "zh" -> "漩涡与腐蚀轮换"; "pt" -> "Rotações Redemoinho e Cáusticas"; else -> "Swirled & Caustic" }
            "misc" -> when (lang) { "fr" -> "Misc"; "es" -> "Misc"; "de" -> "Misc"; "zh" -> "杂项"; "pt" -> "Misc"; else -> "Misc" }
            "planter_misc_sub" -> when (lang) { "fr" -> "Drops & bonus spéciaux"; "es" -> "Recompensas especiales"; "de" -> "Spezial-Drops & Boni"; "zh" -> "特殊掉落与奖励"; "pt" -> "Drops e bônus especiais"; else -> "Special drops & bonuses" }
            "dispensers" -> when (lang) { "fr" -> "Distributeurs"; "es" -> "Dispensadores"; "de" -> "Spender"; "zh" -> "分配器"; "pt" -> "Dispensadores"; else -> "Dispensers" }
            "dispensers_sub" -> when (lang) { "fr" -> "Recharges de champs"; "es" -> "Tiempos de recarga"; "de" -> "Feld-Cooldowns"; "zh" -> "场地冷却"; "pt" -> "Cooldowns de campo"; else -> "Field cooldowns" }
            "beesmas" -> when (lang) { "fr" -> "Beesmas"; "es" -> "Beesmas"; "de" -> "Beesmas"; "zh" -> "蜜蜂节"; "pt" -> "Beesmas"; else -> "Beesmas" }
            "beesmas_sub" -> when (lang) { "fr" -> "Timers saisonniers"; "es" -> "Temporizadores de temporada"; "de" -> "Saisonale Timer"; "zh" -> "季节性计时器"; "pt" -> "Timers sazonais"; else -> "Seasonal timers" }
            "bosses" -> when (lang) { "fr" -> "Boss & Monstres"; "es" -> "Jefes y Monstruos"; "de" -> "Bosse & Monster"; "zh" -> "首领与怪物"; "pt" -> "Chefes e Monstros"; else -> "Bosses" }
            "bosses_sub" -> when (lang) { "fr" -> "Suivi du respawn"; "es" -> "Seguimiento de reaparición"; "de" -> "Respawn-Verfolgung"; "zh" -> "重生追踪"; "pt" -> "Rastreamento de respawn"; else -> "Respawn tracking" }
            "puff & mondo" -> when (lang) { "fr" -> "Puff & Mondo"; "es" -> "Puff y Mondo"; "de" -> "Puff & Mondo"; "zh" -> "Puff 与 Mondo"; "pt" -> "Puff e Mondo"; else -> "Puff & Mondo" }
            "puff_sub" -> when (lang) { "fr" -> "Alertes programmées"; "es" -> "Alertas programadas"; "de" -> "Geplante Warnungen"; "zh" -> "预定提醒"; "pt" -> "Alertas agendados"; else -> "Scheduled alerts" }
            "gear goals" -> when (lang) { "fr" -> "Objectifs Équipement"; "es" -> "Objetivos de Equipo"; "de" -> "Ausrüstungsziele"; "zh" -> "装备目标"; "pt" -> "Objetivos de Equipamento"; else -> "Gear Goals" }
            "gear_sub" -> when (lang) { "fr" -> "Arbre de craft & mélangeur"; "es" -> "Árbol de crafteo y batidora"; "de" -> "Craft- & Mixer-Baum"; "zh" -> "合成与搅拌树"; "pt" -> "Árvore de craft e misturador"; else -> "Craft & blender tree" }
            "bond calculator" -> when (lang) { "fr" -> "Calculateur d'Amitié"; "es" -> "Calculadora de Vínculo"; "de" -> "Bindungsrechner"; "zh" -> "亲密度计算器"; "pt" -> "Calculadora de Vínculo"; else -> "Bond Calculator" }
            "bond_sub" -> when (lang) { "fr" -> "Coût niveaux 1–25"; "es" -> "Costo niveles 1–25"; "de" -> "Kosten Level 1–25"; "zh" -> "1–25 级消耗"; "pt" -> "Custo níveis 1–25"; else -> "Level 1–25 cost" }
            "beequip optimizer" -> when (lang) { "fr" -> "Optimiseur Beequip"; "es" -> "Optimizador Beequip"; "de" -> "Beequip Optimierer"; "zh" -> "Beequip 优化器"; "pt" -> "Otimizador Beequip"; else -> "Beequip Optimizer" }
            "beequip_sub" -> when (lang) { "fr" -> "Solveur de cire"; "es" -> "Solucionador de cera"; "de" -> "Wachs-Löser"; "zh" -> "蜡求解器"; "pt" -> "Solucionador de cera"; else -> "Wax solver" }

            // Items & Timers
            "strawberry" -> when (lang) { "fr" -> "Fraise"; "es" -> "Fresa"; "de" -> "Erdbeere"; "zh" -> "草莓"; "pt" -> "Morango"; else -> "Strawberry" }
            "blueberry" -> when (lang) { "fr" -> "Myrtille"; "es" -> "Arándano"; "de" -> "Blaubeere"; "zh" -> "蓝莓"; "pt" -> "Mirtilo"; else -> "Blueberry" }
            "treat" -> when (lang) { "fr" -> "Friandise"; "es" -> "Caramelo"; "de" -> "Leckerli"; "zh" -> "零食"; "pt" -> "Petisco"; else -> "Treat" }
            "honey" -> when (lang) { "fr" -> "Miel"; "es" -> "Miel"; "de" -> "Honig"; "zh" -> "蜂蜜"; "pt" -> "Mel"; else -> "Honey" }
            "coconut" -> when (lang) { "fr" -> "Noix de coco"; "es" -> "Coco"; "de" -> "Kokosnuss"; "zh" -> "椰子"; "pt" -> "Coco"; else -> "Coconut" }
            "glue" -> when (lang) { "fr" -> "Colle"; "es" -> "Pegamento"; "de" -> "Kleber"; "zh" -> "胶水"; "pt" -> "Cola"; else -> "Glue" }
            "robo pass" -> when (lang) { "fr" -> "Passe Robo"; "es" -> "Pase Robo"; "de" -> "Robo-Pass"; "zh" -> "机器人通行证"; "pt" -> "Passe Robo"; else -> "Robo pass" }
            "ant pass" -> when (lang) { "fr" -> "Passe Fourmi"; "es" -> "Pase Hormiga"; "de" -> "Ameisen-Pass"; "zh" -> "蚂蚁通行证"; "pt" -> "Passe Formiga"; else -> "Ant pass" }
            "royal jelly" -> when (lang) { "fr" -> "Gelée Royale"; "es" -> "Jalea Real"; "de" -> "Gelee Royale"; "zh" -> "皇家果冻"; "pt" -> "Geléia Real"; else -> "Royal jelly" }
            "meteor" -> when (lang) { "fr" -> "Météore"; "es" -> "Meteoro"; "de" -> "Meteor"; "zh" -> "流星"; "pt" -> "Meteoro"; else -> "Meteor" }
            "honey storm" -> when (lang) { "fr" -> "Tempête de miel"; "es" -> "Tormenta de miel"; "de" -> "Honigsturm"; "zh" -> "蜂蜜风暴"; "pt" -> "Tempestade de mel"; else -> "Honey storm" }
            "coconut crab" -> when (lang) { "fr" -> "Crabe Coco"; "es" -> "Cangrejo Coco"; "de" -> "Kokos-Krabbe"; "zh" -> "椰子蟹"; "pt" -> "Caranguejo Coco"; else -> "Coconut crab" }
            "tunnel bear" -> when (lang) { "fr" -> "Ours Tunnel"; "es" -> "Oso Túnel"; "de" -> "Tunnelbär"; "zh" -> "隧道熊"; "pt" -> "Urso do Túnel"; else -> "Tunnel bear" }
            "king beetle" -> when (lang) { "fr" -> "Roi des Coléoptères"; "es" -> "Escarabajo Rey"; "de" -> "Käferkönig"; "zh" -> "甲虫王"; "pt" -> "Besouro Rei"; else -> "King beetle" }
            "commando chick" -> when (lang) { "fr" -> "Poussin Commando"; "es" -> "Pollito Comando"; "de" -> "Kommando-Küken"; "zh" -> "特种兵小鸡"; "pt" -> "Pintinho Comando"; else -> "Commando chick" }
            "snail" -> when (lang) { "fr" -> "Escargot"; "es" -> "Caracol"; "de" -> "Schnecke"; "zh" -> "蜗牛"; "pt" -> "Caracol"; else -> "Snail" }

            else -> null
        }
    }
}
