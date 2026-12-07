package com.smartplacement.student;

import java.util.Locale;

public final class SkillNameNormalizer {

    private SkillNameNormalizer() {
    }

    public static String normalize(String skillName) {
        return skillName.trim().toLowerCase(Locale.ROOT);
    }
}
