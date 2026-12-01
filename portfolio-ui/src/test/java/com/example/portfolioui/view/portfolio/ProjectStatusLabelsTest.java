package com.example.portfolioui.view.portfolio;

import com.example.portfolioui.dto.project.ProjectStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectStatusLabelsTest {

    @Test
    void translatedStatusesAndAvailableActionsMatchDomainRules() {
        assertEquals("Запланирован", ProjectStatusLabels.label(ProjectStatus.PLANNED));
        assertEquals("Выполняется", ProjectStatusLabels.label(ProjectStatus.IN_PROGRESS));
        assertEquals("Завершён", ProjectStatusLabels.label(ProjectStatus.COMPLETED));
        assertEquals("Отменён", ProjectStatusLabels.label(ProjectStatus.CANCELLED));
        assertTrue(ProjectStatusLabels.canCancel(ProjectStatus.PLANNED));
        assertTrue(ProjectStatusLabels.canCancel(ProjectStatus.IN_PROGRESS));
        assertFalse(ProjectStatusLabels.canCancel(ProjectStatus.COMPLETED));
        assertFalse(ProjectStatusLabels.canCancel(ProjectStatus.CANCELLED));
        assertTrue(ProjectStatusLabels.canTransfer(ProjectStatus.COMPLETED));
        assertFalse(ProjectStatusLabels.canTransfer(ProjectStatus.CANCELLED));
    }
}
