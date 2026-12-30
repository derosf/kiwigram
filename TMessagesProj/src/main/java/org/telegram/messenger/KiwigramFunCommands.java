package org.telegram.messenger;

import java.util.Random;

/**
 * Fun inline chat mini-commands evaluated right before sending:
 * - .coin / .монетка -> flips a coin (with a rare 2% edge landing!)
 * - .roll [max] / .roll [min max] -> rolls a die (default 1..6)
 * - .8ball [question] / .шар [вопрос] -> Magic 8-Ball answer
 * - .kiwi -> playful kiwi mood meter
 */
public final class KiwigramFunCommands {

    private static final Random RANDOM = new Random();

    private static final String[] EIGHT_BALL_ANSWERS = new String[]{
            "Однозначно да! ✨",
            "Без сомнений 👍",
            "Да, точно 🥝",
            "Скорее всего да",
            "Хорошие перспективы",
            "Спроси чуть позже 🤔",
            "Сейчас сложно сказать...",
            "Звёзды молчат 🌌",
            "Даже не рассчитывай",
            "Мой ответ — нет",
            "Весьма сомнительно",
            "100% имба, делай! 🔥"
    };

    private static final String[] KIWI_MOODS = new String[]{
            "Спелый и заряженный на 100% 🥝⚡",
            "Сочный киви-вайб ✨",
            "Режим невесомости 🪐",
            "Максимальный чилл 🍃",
            "Легендарный золотой киви 🏆",
            "Прыгучее настроение!"
    };

    private KiwigramFunCommands() {}

    public static CharSequence tryExpand(CharSequence raw) {
        if (raw == null || raw.length() < 4) {
            return null;
        }
        String s = raw.toString().trim();
        if (s.isEmpty() || s.charAt(0) != '.') {
            return null;
        }
        String lower = s.toLowerCase();

        // .coin / .монетка
        if (lower.equals(".coin") || lower.equals(".монетка")) {
            int r = RANDOM.nextInt(100);
            if (r < 2) {
                return "🪙 Монетка встала на ребро! 😳";
            }
            return (r % 2 == 0) ? "🪙 Выпал Орёл!" : "🪙 Выпала Решка!";
        }

        // .kiwi
        if (lower.equals(".kiwi") || lower.equals(".киви")) {
            return "🥝 " + KIWI_MOODS[RANDOM.nextInt(KIWI_MOODS.length)];
        }

        // .roll [max] or .roll [min max]
        if (lower.equals(".roll") || lower.startsWith(".roll ") || lower.equals(".кубик") || lower.startsWith(".кубик ")) {
            String[] parts = s.split("\\s+");
            int min = 1;
            int max = 6;
            try {
                if (parts.length == 2) {
                    max = Math.max(2, Math.min(1_000_000, Integer.parseInt(parts[1])));
                } else if (parts.length >= 3) {
                    int a = Integer.parseInt(parts[1]);
                    int b = Integer.parseInt(parts[2]);
                    min = Math.min(a, b);
                    max = Math.max(a, b);
                    if (max - min > 1_000_000) max = min + 1_000_000;
                }
            } catch (Throwable ignored) {
                min = 1;
                max = 6;
            }
            int res = min + RANDOM.nextInt(Math.max(1, max - min + 1));
            if (min == 1 && max == 6) {
                return "🎲 Кубик: " + res;
            }
            return "🎲 Бросок (" + min + "–" + max + "): " + res;
        }

        // .8ball [question] / .шар [вопрос]
        if (lower.equals(".8ball") || lower.startsWith(".8ball ") || lower.equals(".шар") || lower.startsWith(".шар ")) {
            int sp = s.indexOf(' ');
            String q = sp > 0 ? s.substring(sp + 1).trim() : "";
            String ans = EIGHT_BALL_ANSWERS[RANDOM.nextInt(EIGHT_BALL_ANSWERS.length)];
            if (q.isEmpty()) {
                return "🎱 Шар судьбы: " + ans;
            }
            return "🎱 «" + q + "»\n→ " + ans;
        }

        return null;
    }
}
