package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolutionHelper skillResolutionHelper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolutionHelper skillResolutionHelper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolutionHelper = skillResolutionHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projectRepository.findByTechStackSkill(skill)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "id", developerId);
        }
        return projectRepository.findAllByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = developerRepository.findById(dto.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", dto.getOwnerId()));

        String title = dto.getProjectTitle().trim();
        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId(title, owner.getDeveloperId())) {
            throw new ConflictException("Developer already owns a project with title: " + title);
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setDescription(dto.getDescription());
        project.setOwner(owner);
        project.setGithubUrl(dto.getGithubUrl());
        project.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStack()));
        syncMembers(project, dto.getMembers());

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));

        Developer owner = developerRepository.findById(dto.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", dto.getOwnerId()));

        String title = dto.getProjectTitle().trim();
        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), id)) {
            throw new ConflictException("Developer already owns another project with title: " + title);
        }

        existing.setProjectTitle(title);
        existing.setDescription(dto.getDescription());
        existing.setOwner(owner);
        existing.setGithubUrl(dto.getGithubUrl());
        existing.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStack()));
        syncMembers(existing, dto.getMembers());

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));

        Developer targetOwner = existing.getOwner();
        if (dto.getOwnerId() != null) {
            targetOwner = developerRepository.findById(dto.getOwnerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", dto.getOwnerId()));
        }

        String targetTitle = dto.getProjectTitle() != null
                ? dto.getProjectTitle().trim()
                : existing.getProjectTitle();

        if (dto.getProjectTitle() != null || dto.getOwnerId() != null) {
            if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                    targetTitle, targetOwner.getDeveloperId(), id)) {
                throw new ConflictException("Developer already owns another project with title: " + targetTitle);
            }
        }

        if (dto.getProjectTitle() != null) {
            existing.setProjectTitle(targetTitle);
        }
        if (dto.getDescription() != null) {
            existing.setDescription(dto.getDescription());
        }
        if (dto.getOwnerId() != null) {
            existing.setOwner(targetOwner);
        }
        if (dto.getGithubUrl() != null) {
            existing.setGithubUrl(dto.getGithubUrl());
        }
        if (dto.getTechStack() != null) {
            existing.setTechStack(skillResolutionHelper.resolveSkills(dto.getTechStack()));
        }
        if (dto.getMembers() != null) {
            syncMembers(existing, dto.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    private void syncMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        if (project.getMembers() == null) {
            project.setMembers(new ArrayList<>());
        }

        if (memberRequests == null || memberRequests.isEmpty()) {
            project.getMembers().clear();
            return;
        }

        // Preserve order and reject duplicate developer IDs in the request payload
        Map<Long, ProjectMemberRole> desiredRoles = new LinkedHashMap<>();
        for (ProjectMemberRequestDTO req : memberRequests) {
            Long devId = req.getDeveloperId();
            if (desiredRoles.containsKey(devId)) {
                throw new ConflictException("Duplicate member developerId in request: " + devId);
            }
            desiredRoles.put(devId, req.getRole() != null ? req.getRole() : ProjectMemberRole.CONTRIBUTOR);
        }

        // Remove members no longer present, and update roles in place for retained members
        // to avoid violating (developer_id, project_id) unique constraint during flush
        Map<Long, ProjectMember> existingByDevId = new LinkedHashMap<>();
        project.getMembers().removeIf(member -> {
            Long existingDevId = member.getDeveloper().getDeveloperId();
            if (!desiredRoles.containsKey(existingDevId)) {
                return true;
            }
            existingByDevId.put(existingDevId, member);
            return false;
        });

        for (Map.Entry<Long, ProjectMemberRole> entry : desiredRoles.entrySet()) {
            Long devId = entry.getKey();
            ProjectMemberRole role = entry.getValue();
            ProjectMember existingMember = existingByDevId.get(devId);
            if (existingMember != null) {
                existingMember.setRole(role);
            } else {
                Developer dev = developerRepository.findById(devId)
                        .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", devId));
                project.getMembers().add(new ProjectMember(dev, project, role));
            }
        }
    }
}
