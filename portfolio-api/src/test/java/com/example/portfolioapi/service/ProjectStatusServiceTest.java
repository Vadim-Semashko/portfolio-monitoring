package com.example.portfolioapi.service;

import com.example.portfolioapi.entity.Project;
import com.example.portfolioapi.entity.ProjectStatus;
import com.example.portfolioapi.entity.Portfolio;
import com.example.portfolioapi.entity.Role;
import com.example.portfolioapi.entity.User;
import com.example.portfolioapi.entity.TaskProgress;
import com.example.portfolioapi.repository.ProjectRepository;
import com.example.portfolioapi.repository.TaskProgressRepository;
import com.example.portfolioapi.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectStatusServiceTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskProgressRepository progressRepository;

    private ProjectStatusService statusService;

    @BeforeEach
    void setUp() {
        statusService = new ProjectStatusService(projectRepository, taskRepository, progressRepository);
    }

    @Test
    void projectWithoutTasksRemainsPlanned() {
        Project project = project(ProjectStatus.IN_PROGRESS);
        when(projectRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(project));
        when(taskRepository.countByPlan_Project_Id(5L)).thenReturn(0L);

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.PLANNED, project.getStatus());
        verify(progressRepository, never()).findLatestByProjectId(5L);
    }

    @Test
    void missingProgressIsTreatedAsZeroAndStartedWorkMakesProjectInProgress() {
        Project project = project(ProjectStatus.PLANNED);
        TaskProgress progress = progress("25.00");

        when(projectRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(project));
        when(taskRepository.countByPlan_Project_Id(5L)).thenReturn(2L);
        when(progressRepository.findLatestByProjectId(5L)).thenReturn(List.of(progress));

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.IN_PROGRESS, project.getStatus());
    }

    @Test
    void allTasksAtOneHundredPercentMakesProjectCompleted() {
        Project project = project(ProjectStatus.IN_PROGRESS);

        TaskProgress progress1 = progress("100.00");
        TaskProgress progress2 = progress("100.00");

        when(projectRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(project));
        when(taskRepository.countByPlan_Project_Id(5L))
                .thenReturn(2L);
        when(progressRepository.findLatestByProjectId(5L))
                .thenReturn(List.of(progress1, progress2));

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.COMPLETED, project.getStatus());
    }

    @Test
    void allLatestProgressRecordsAtZeroMakesProjectPlanned() {
        Project project = project(ProjectStatus.IN_PROGRESS);

        TaskProgress progress1 = progress("0.00");
        TaskProgress progress2 = progress("0.00");

        when(projectRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(project));
        when(taskRepository.countByPlan_Project_Id(5L))
                .thenReturn(2L);
        when(progressRepository.findLatestByProjectId(5L))
                .thenReturn(List.of(progress1, progress2));

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.PLANNED, project.getStatus());
    }


    @Test
    void addingAnUnstartedTaskMovesCompletedProjectBackToInProgress() {
        Project project = project(ProjectStatus.COMPLETED);

        TaskProgress progress1 = progress("100.00");
        TaskProgress progress2 = progress("100.00");

        when(projectRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(project));
        when(taskRepository.countByPlan_Project_Id(5L))
                .thenReturn(3L);
        when(progressRepository.findLatestByProjectId(5L))
                .thenReturn(List.of(progress1, progress2));

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.IN_PROGRESS, project.getStatus());
    }

    @Test
    void cancelledStatusIsTerminalAndIsNotRecalculated() {
        Project project = project(ProjectStatus.CANCELLED);
        when(projectRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(project));

        statusService.recalculateStatus(5L);

        assertEquals(ProjectStatus.CANCELLED, project.getStatus());
        verify(taskRepository, never()).countByPlan_Project_Id(5L);
        verify(progressRepository, never()).findLatestByProjectId(5L);
    }

    private Project project(ProjectStatus status) {
        User portfolioManager = new User(
                new Role("PORTFOLIO_MANAGER", "Portfolio manager"),
                "portfolio-manager",
                "password-hash",
                "Portfolio Manager",
                "portfolio@example.com"
        );
        User projectManager = new User(
                new Role("PROJECT_MANAGER", "Project manager"),
                "project-manager",
                "password-hash",
                "Project Manager",
                "project@example.com"
        );
        Portfolio portfolio = new Portfolio(portfolioManager, "Portfolio", null);
        Project project = new Project(
                portfolio,
                projectManager,
                "Project",
                null,
                java.time.LocalDate.of(2026, 1, 1),
                java.time.LocalDate.of(2026, 12, 31)
        );
        ReflectionTestUtils.setField(project, "id", 5L);
        project.setStatus(status);
        return project;
    }

    private TaskProgress progress(String percent) {
        TaskProgress progress = org.mockito.Mockito.mock(TaskProgress.class);
        when(progress.getCompletionPercent()).thenReturn(new BigDecimal(percent));
        return progress;
    }
}
