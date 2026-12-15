package com.arcanevfx.skill;

import com.arcanevfx.skill.impl.CrimsonSlashSkill;
import com.arcanevfx.skill.impl.SolarBeamSkill;
import com.arcanevfx.skill.impl.VoidNovaSkill;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Central registry for all skills in ArcaneVFX.
 * Register custom skills here to make them available to keybinds, catalysts, and commands.
 */
public final class SkillRegistry {

    private static final Map<ResourceLocation, Skill> SKILLS = new LinkedHashMap<>();

    private SkillRegistry() {}

    public static void registerDefaults() {
        register(new CrimsonSlashSkill());
        register(new SolarBeamSkill());
        register(new VoidNovaSkill());
    }

    public static void register(Skill skill) {
        SKILLS.put(skill.getId(), skill);
    }

    public static Optional<Skill> get(ResourceLocation id) {
        return Optional.ofNullable(SKILLS.get(id));
    }

    public static Collection<Skill> all() {
        return Collections.unmodifiableCollection(SKILLS.values());
    }

    public static List<Skill> orderedList() {
        return new ArrayList<>(SKILLS.values());
    }

    public static Skill getNext(ResourceLocation currentId) {
        List<Skill> list = orderedList();
        if (list.isEmpty()) {
            return null;
        }
        if (currentId == null) {
            return list.get(0);
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(currentId)) {
                return list.get((i + 1) % list.size());
            }
        }
        return list.get(0);
    }
}
