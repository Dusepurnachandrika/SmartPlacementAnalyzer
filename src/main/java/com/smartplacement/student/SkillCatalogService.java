package com.smartplacement.student;

import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkillCatalogService {

    private final SkillRepository skillRepository;

    public SkillCatalogService(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Skill getOrCreate(String name) {
        return skillRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> skillRepository.saveAndFlush(new Skill(name)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<Skill> findByName(String name) {
        return skillRepository.findByNameIgnoreCase(name);
    }
}
