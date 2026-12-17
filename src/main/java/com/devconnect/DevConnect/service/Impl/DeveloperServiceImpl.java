package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolutionHelper skillResolutionHelper;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillResolutionHelper skillResolutionHelper) {
        this.developerRepository = developerRepository;
        this.skillResolutionHelper = skillResolutionHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        return developerRepository.getDeveloperBySkill(skill)
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        if (developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())) {
            throw new ConflictException("Developer with this email or phone number already exists");
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(dto.getName());
        newDeveloper.setEmail(dto.getEmail());
        newDeveloper.setPhoneNumber(dto.getPhoneNumber());
        newDeveloper.setBio(dto.getBio());
        newDeveloper.setLinkedInURL(dto.getLinkedInUrl());
        newDeveloper.setGitHubURL(dto.getGithubUrl());
        newDeveloper.setYearsOfExperience(dto.getYearsOfExperience());
        newDeveloper.setSkills(skillResolutionHelper.resolveSkills(dto.getSkills()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));

        validateUniqueConstraintsForUpdate(developerId, dto.getEmail(), dto.getPhoneNumber());

        existing.setName(dto.getName());
        existing.setEmail(dto.getEmail());
        existing.setPhoneNumber(dto.getPhoneNumber());
        existing.setBio(dto.getBio());
        existing.setGitHubURL(dto.getGithubUrl());
        existing.setLinkedInURL(dto.getLinkedInUrl());
        existing.setYearsOfExperience(dto.getYearsOfExperience());
        existing.setSkills(skillResolutionHelper.resolveSkills(dto.getSkills()));

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));

        if (dto.getEmail() != null &&
                developerRepository.existsByEmailAndDeveloperIdNot(dto.getEmail(), developerId)) {
            throw new ConflictException("Another developer already uses email: " + dto.getEmail());
        }
        if (dto.getPhoneNumber() != null &&
                developerRepository.existsByPhoneNumberAndDeveloperIdNot(dto.getPhoneNumber(), developerId)) {
            throw new ConflictException("Another developer already uses phone number: " + dto.getPhoneNumber());
        }

        if (dto.getName() != null) {
            existing.setName(dto.getName());
        }
        if (dto.getEmail() != null) {
            existing.setEmail(dto.getEmail());
        }
        if (dto.getPhoneNumber() != null) {
            existing.setPhoneNumber(dto.getPhoneNumber());
        }
        if (dto.getBio() != null) {
            existing.setBio(dto.getBio());
        }
        if (dto.getGithubUrl() != null) {
            existing.setGitHubURL(dto.getGithubUrl());
        }
        if (dto.getLinkedInUrl() != null) {
            existing.setLinkedInURL(dto.getLinkedInUrl());
        }
        if (dto.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (dto.getSkills() != null) {
            existing.setSkills(skillResolutionHelper.resolveSkills(dto.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private void validateUniqueConstraintsForUpdate(Long developerId, String email, String phoneNumber) {
        if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new ConflictException("Another developer already uses email: " + email);
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new ConflictException("Another developer already uses phone number: " + phoneNumber);
        }
    }
}
