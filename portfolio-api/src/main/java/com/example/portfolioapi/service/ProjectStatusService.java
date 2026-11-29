package com.example.portfolioapi.service;

import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProjectStatusService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final TaskProgressRepository progressRepository;

    public ProjectStatusService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            TaskProgressRepository progressRepository
    ) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.progressRepository = progressRepository;
    }

    @Transactional
    public void recalculateStatus(Long projectId) {
        Project project = projectRepository.findByIdForUpdate(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Проект не найден"
                ));

        if (project.getStatus() == ProjectStatus.CANCELLED) {
            return;
        }

        long taskCount = taskRepository.countByPlan_Project_Id(projectId);
        if (taskCount == 0) {
            project.setStatus(ProjectStatus.PLANNED);
            return;
        }

        List<TaskProgress> latestProgress = progressRepository.findLatestByProjectId(projectId);

        long completedTaskCount = latestProgress.stream()
                .filter(progress -> progress.getCompletionPercent().compareTo(ONE_HUNDRED) >= 0)
                .count();

        if (completedTaskCount == taskCount) {
            project.setStatus(ProjectStatus.COMPLETED);
            return;
        }

        boolean hasStartedWork = latestProgress.stream()
                .anyMatch(progress -> progress.getCompletionPercent().compareTo(ZERO) > 0);

        project.setStatus(hasStartedWork ? ProjectStatus.IN_PROGRESS : ProjectStatus.PLANNED);
    }
}
