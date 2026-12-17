package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared helper for resolving skill names against SkillRepository while avoiding duplicates.
 */
@Component
public class SkillResolutionHelper {

    private final SkillRepository skillRepository;

    public SkillResolutionHelper(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        Set<String> seenLower = new LinkedHashSet<>();
        List<Skill> resolved = new ArrayList<>();

        for (String rawName : skillNames) {
            if (rawName == null) {
                continue;
            }
            String trimmed = rawName.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String key = trimmed.toLowerCase();
            if (!seenLower.add(key)) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> skillRepository.save(new Skill(trimmed, "General")));
            resolved.add(skill);
        }

        return resolved;
    }
}
