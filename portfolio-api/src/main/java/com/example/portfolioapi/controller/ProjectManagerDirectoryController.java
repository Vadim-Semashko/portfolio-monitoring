package com.example.portfolioapi.controller;

import com.example.portfolioapi.dto.user.ProjectManagerOptionResponse;
import com.example.portfolioapi.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/project-managers")
public class ProjectManagerDirectoryController {

    private final UserRepository userRepository;

    public ProjectManagerDirectoryController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ProjectManagerOptionResponse> getManagers(Authentication authentication) {
        return userRepository
                .findByRole_NameAndActiveTrue("PROJECT_MANAGER")
                .stream()
                .map(user -> new ProjectManagerOptionResponse(
                        user.getId(),
                        user.getFullName(),
                        user.getUsername()
                ))
                .toList();
    }
}
