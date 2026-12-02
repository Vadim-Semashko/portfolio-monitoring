package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ActualCostApiClient;
import com.example.portfolioui.client.ProjectApiClient;
import com.example.portfolioui.client.ProjectPlanApiClient;
import com.example.portfolioui.client.TaskApiClient;
import com.example.portfolioui.client.TaskProgressApiClient;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskActivityWiringTest {
    @Test
    void projectDetailsWiresProgressAndCostClients() throws NoSuchMethodException {
        assertNotNull(ProjectDetailsView.class.getConstructor(
                ProjectApiClient.class,
                ProjectPlanApiClient.class,
                TaskApiClient.class,
                TaskProgressApiClient.class,
                ActualCostApiClient.class,
                UiNotifications.class,
                AuthenticationContext.class
        ));
    }

    @Test
    void activityIsARegularDialogNotAnUnprotectedNewRoute() {
        assertTrue(Dialog.class.isAssignableFrom(TaskActivityDialog.class));
    }
}
