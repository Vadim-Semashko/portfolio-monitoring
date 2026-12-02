package com.example.portfolioui.view.project;

import com.example.portfolioui.client.ActualCostApiClient;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.cost.ActualCostResponse;
import com.example.portfolioui.dto.project.ProjectResponse;
import com.example.portfolioui.dto.task.TaskResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public final class ActualCostSection extends VerticalLayout {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ActualCostApiClient client;
    private final ProjectResponse project;
    private final TaskResponse task;
    private final UiNotifications notifications;
    private final boolean canEdit;

    private final DatePicker fromDate = new DatePicker("С даты");
    private final DatePicker toDate = new DatePicker("По дату");
    private final Span periodError = new Span();
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Grid<ActualCostResponse> grid = new Grid<>(ActualCostResponse.class, false);
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");
    private final Button addCost = new Button("Добавить затраты");
    private int pageIndex;
    private DateRange activeRange = DateRange.all();

    public ActualCostSection(
            ActualCostApiClient client,
            ProjectResponse project,
            TaskResponse task,
            UiNotifications notifications,
            boolean canEdit
    ) {
        this.client = client;
        this.project = project;
        this.task = task;
        this.notifications = notifications;
        this.canEdit = canEdit;
        setPadding(false);
        setSpacing(true);
        setWidthFull();
        add(new Paragraph("Фактические затраты по работе. За одну дату можно зарегистрировать несколько записей."));
        add(filters());
        periodError.getStyle().set("color", "var(--lumo-error-text-color)");
        add(periodError);
        addCost.getElement().getThemeList().add("primary");
        addCost.setVisible(canEdit);
        addCost.setEnabled(canEdit && !project.startDate().isAfter(LocalDate.now()));
        addCost.addClickListener(event -> openForm(null));
        add(addCost);
        configureGrid();
        add(grid, pager());
    }

    private HorizontalLayout filters() {
        fromDate.setClearButtonVisible(true);
        toDate.setClearButtonVisible(true);
        fromDate.setWidth("160px");
        toDate.setWidth("160px");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::title);
        sort.setValue(SortOption.DATE_DESC);
        sort.setWidth("205px");
        pageSize.setItems(10, 20, 50, 100);
        pageSize.setValue(20);
        pageSize.setWidth("125px");
        Button apply = new Button("Применить", event -> applyFilters());
        Button reset = new Button("Сбросить", event -> {
            fromDate.clear();
            toDate.clear();
            periodError.setText("");
            activeRange = DateRange.all();
            pageIndex = 0;
            refresh();
        });
        sort.addValueChangeListener(event -> resetAndRefresh());
        pageSize.addValueChangeListener(event -> resetAndRefresh());
        HorizontalLayout row = new HorizontalLayout(fromDate, toDate, sort, pageSize, apply, reset);
        row.setWrap(true);
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.END);
        return row;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.setHeight("290px");
        grid.addColumn(row -> DATE.format(row.costDate())).setHeader("Дата").setAutoWidth(true);
        grid.addColumn(row -> amount(row.amount())).setHeader("Сумма").setAutoWidth(true);
        grid.addColumn(row -> row.description() == null || row.description().isBlank()
                ? "—" : row.description()).setHeader("Описание").setAutoWidth(true);
        if (canEdit) {
            grid.addComponentColumn(row -> {
                Button edit = new Button("Изменить", event -> openForm(row));
                edit.getElement().getThemeList().add("small");
                return edit;
            }).setHeader("Действия").setAutoWidth(true);
        }
    }

    private HorizontalLayout pager() {
        previous.setEnabled(false);
        next.setEnabled(false);
        previous.addClickListener(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                refresh();
            }
        });
        next.addClickListener(event -> {
            pageIndex++;
            refresh();
        });
        HorizontalLayout row = new HorizontalLayout(pageInfo, previous, next);
        row.setWidthFull();
        row.expand(pageInfo);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    private void applyFilters() {
        Map<String, String> errors = TaskActivityValidator.validatePeriod(fromDate.getValue(), toDate.getValue());
        periodError.setText(errors.getOrDefault("period", ""));
        if (!errors.isEmpty()) return;
        activeRange = DateRange.between(fromDate.getValue(), toDate.getValue());
        pageIndex = 0;
        refresh();
    }

    private void resetAndRefresh() {
        pageIndex = 0;
        refresh();
    }

    public void refresh() {
        try {
            PageResponse<ActualCostResponse> response = client.history(
                    task.id(), activeRange,
                    PageQuery.of(pageIndex, pageSize.getValue(), sort.getValue().apiSort())
            );
            if (pageIndex > 0 && pageIndex >= response.totalPages()) {
                pageIndex = Math.max(0, response.totalPages() - 1);
                refresh();
                return;
            }
            grid.setItems(response.content() == null ? List.of() : response.content());
            pageInfo.setText(response.totalElements() == 0
                    ? "Записей затрат нет"
                    : "Записей: " + response.totalElements() + " · страница " + (pageIndex + 1)
                        + " из " + response.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(pageIndex < response.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить затраты");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private void openForm(ActualCostResponse existing) {
        if (!canEdit) return;
        new ActualCostFormDialog(client, notifications, project, task, existing, this::refresh).open();
    }

    private static String amount(BigDecimal value) {
        return value == null ? "—" : value.toPlainString() + " ден. ед.";
    }

    enum SortOption {
        DATE_DESC("Дата (сначала новые)", "costDate,desc"),
        DATE_ASC("Дата (сначала старые)", "costDate,asc"),
        AMOUNT_DESC("Сумма (по убыванию)", "amount,desc");
        private final String title;
        private final String apiSort;
        SortOption(String title, String apiSort) {
            this.title = title;
            this.apiSort = apiSort;
        }
        String title() { return title; }
        String apiSort() { return apiSort; }
    }
}
