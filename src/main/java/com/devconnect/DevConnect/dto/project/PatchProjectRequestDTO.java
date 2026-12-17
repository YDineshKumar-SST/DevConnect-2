package com.devconnect.DevConnect.dto.project;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Request DTO for partial update (PATCH) of an existing Project.
 * Null / omitted fields leave existing values unchanged.
 * Explicit null values are treated as omitted (not cleared); pass [] for techStack or members to clear them.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Project title must be between 2 and 150 characters")
    private String projectTitle;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private Long ownerId;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;

    private List<String> techStack;

    @Valid
    private List<ProjectMemberRequestDTO> members;

    public PatchProjectRequestDTO() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}
