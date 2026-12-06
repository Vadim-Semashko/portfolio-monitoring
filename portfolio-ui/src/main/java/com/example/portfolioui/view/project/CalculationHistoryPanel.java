package com.example.portfolioui.view.project;

import com.example.portfolioui.client.EarnedValueApiClient;
import com.example.portfolioui.client.ForecastApiClient;
import com.example.portfolioui.client.query.DateRange;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.evm.EarnedValueResponse;
import com.example.portfolioui.dto.forecast.ForecastResponse;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

public final class CalculationHistoryPanel extends VerticalLayout {
    private final EarnedValueApiClient evmClient;
    private final ForecastApiClient forecastClient;
    private final UiNotifications notifications;
    private final Consumer<LocalDate> onSelectDate;

    private final DatePicker fromDate = new DatePicker("С даты");
    private final DatePicker toDate = new DatePicker("По дату");
    private final Span filterError = new Span();
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final ComboBox<HistorySort> sort = new ComboBox<>("Сортировка");
    private final Tab evmTab = new Tab("История EVM");
    private final Tab forecastTab = new Tab("История прогнозов");
    private final Grid<EarnedValueResponse> evmGrid = new Grid<>(EarnedValueResponse.class, false);
    private final Grid<ForecastResponse> forecastGrid = new Grid<>(ForecastResponse.class, false);
    private final Span pagerInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");

    private long projectId;
    private DateRange activeRange = DateRange.all();
    private int evmPage;
    private int forecastPage;

    public CalculationHistoryPanel(
            EarnedValueApiClient evmClient,
            ForecastApiClient forecastClient,
            UiNotifications notifications,
            Consumer<LocalDate> onSelectDate
    ) {
        this.evmClient = evmClient;
        this.forecastClient = forecastClient;
        this.notifications = notifications;
        this.onSelectDate = onSelectDate;

        setWidthFull();
        setPadding(false);
        add(buildFilters());
        filterError.getStyle().set("color", "var(--lumo-error-text-color)");
        add(filterError);

        Tabs tabs = new Tabs(evmTab, forecastTab);
        tabs.addSelectedChangeListener(event -> {
            updateVisibleGrid(tabs);
            refresh();
        });
        add(tabs);
        configureGrids();
        add(evmGrid, forecastGrid, buildPager());
        updateVisibleGrid(tabs);
        setVisible(false);
    }

    public void showProject(long id) {
        if (id != projectId) {
            evmPage = 0;
            forecastPage = 0;
            activeRange = DateRange.all();
            fromDate.clear();
            toDate.clear();
            filterError.setText("");
        }
        projectId = id;
        setVisible(true);
        refresh();
    }

    public void clearProject() {
        projectId = 0;
        evmGrid.setItems(List.of());
        forecastGrid.setItems(List.of());
        setVisible(false);
    }

    public void refresh() {
        if (projectId <= 0) return;
        if (evmGrid.isVisible()) refreshEvm();
        else refreshForecast();
    }

    private HorizontalLayout buildFilters() {
        fromDate.setClearButtonVisible(true);
        toDate.setClearButtonVisible(true);
        fromDate.setWidth("170px");
        toDate.setWidth("170px");
        sort.setItems(HistorySort.values());
        sort.setItemLabelGenerator(HistorySort::label);
        sort.setValue(HistorySort.DATE_DESC);
        sort.setWidth("230px");
        pageSize.setItems(10, 20, 50, 100);
        pageSize.setValue(20);
        pageSize.setWidth("130px");
        Button apply = new Button("Применить", event -> {
            String error = AnalyticsUiRules.periodError(fromDate.getValue(), toDate.getValue());
            filterError.setText(error == null ? "" : error);
            if (error != null) return;
            activeRange = DateRange.between(fromDate.getValue(), toDate.getValue());
            resetPagesAndRefresh();
        });
        Button reset = new Button("Сбросить", event -> {
            fromDate.clear();
            toDate.clear();
            filterError.setText("");
            activeRange = DateRange.all();
            resetPagesAndRefresh();
        });
        sort.addValueChangeListener(event -> resetPagesAndRefresh());
        pageSize.addValueChangeListener(event -> resetPagesAndRefresh());
        HorizontalLayout filters = new HorizontalLayout(fromDate, toDate, sort, pageSize, apply, reset);
        filters.setAlignItems(FlexComponent.Alignment.END);
        filters.setWrap(true);
        filters.setWidthFull();
        return filters;
    }

    private void configureGrids() {
        evmGrid.setWidthFull();
        evmGrid.setHeight("300px");
        evmGrid.addColumn(row -> AnalyticsUiLabels.date(row.reportDate()))
                .setHeader("Отчётная дата").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.money(row.pv()))
                .setHeader("PV").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.money(row.ev()))
                .setHeader("EV").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.money(row.ac()))
                .setHeader("AC").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.money(row.cv()))
                .setHeader("CV").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.money(row.sv()))
                .setHeader("SV").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.ratio(row.cpi()))
                .setHeader("CPI").setAutoWidth(true);
        evmGrid.addColumn(row -> AnalyticsUiLabels.ratio(row.spi()))
                .setHeader("SPI").setAutoWidth(true);
        evmGrid.addComponentColumn(row -> new Button("Просмотреть", event -> onSelectDate.accept(row.reportDate())))
                .setHeader("Действия").setAutoWidth(true);

        forecastGrid.setWidthFull();
        forecastGrid.setHeight("300px");
        forecastGrid.addColumn(row -> AnalyticsUiLabels.date(row.reportDate()))
                .setHeader("Отчётная дата").setAutoWidth(true);
        forecastGrid.addColumn(row -> AnalyticsUiLabels.money(row.bac()))
                .setHeader("BAC").setAutoWidth(true);
        forecastGrid.addColumn(row -> AnalyticsUiLabels.money(row.eac()))
                .setHeader("EAC").setAutoWidth(true);
        forecastGrid.addColumn(row -> row.estimatedDuration() == null
                ? "—" : row.estimatedDuration() + " дн.").setHeader("Прогноз срока").setAutoWidth(true);
        forecastGrid.addColumn(row -> AnalyticsUiLabels.date(row.estimatedEndDate()))
                .setHeader("Прогноз даты").setAutoWidth(true);
        forecastGrid.addComponentColumn(row -> new Button("Просмотреть", event -> onSelectDate.accept(row.reportDate())))
                .setHeader("Действия").setAutoWidth(true);
    }

    private HorizontalLayout buildPager() {
        previous.addClickListener(event -> {
            if (evmGrid.isVisible()) {
                if (evmPage > 0) evmPage--;
            } else if (forecastPage > 0) {
                forecastPage--;
            }
            refresh();
        });
        next.addClickListener(event -> {
            if (evmGrid.isVisible()) evmPage++;
            else forecastPage++;
            refresh();
        });
        HorizontalLayout pager = new HorizontalLayout(pagerInfo, previous, next);
        pager.setAlignItems(FlexComponent.Alignment.CENTER);
        pager.setWidthFull();
        pager.expand(pagerInfo);
        previous.setEnabled(false);
        next.setEnabled(false);
        return pager;
    }

    private void updateVisibleGrid(Tabs tabs) {
        boolean showEvm = tabs.getSelectedTab() == evmTab;
        evmGrid.setVisible(showEvm);
        forecastGrid.setVisible(!showEvm);
    }

    private void resetPagesAndRefresh() {
        evmPage = 0;
        forecastPage = 0;
        refresh();
    }

    private void refreshEvm() {
        try {
            PageResponse<EarnedValueResponse> result = evmClient.history(
                    projectId,
                    activeRange,
                    PageQuery.of(evmPage, pageSize.getValue(), sort.getValue().apiSort())
            );
            if (evmPage > 0 && evmPage >= result.totalPages()) {
                evmPage = Math.max(0, result.totalPages() - 1);
                refreshEvm();
                return;
            }
            evmGrid.setItems(result.content() == null ? List.of() : result.content());
            updatePager(result.totalElements(), result.totalPages(), evmPage);
        } catch (RuntimeException error) {
            evmGrid.setItems(List.of());
            pagerInfo.setText("Не удалось загрузить историю EVM");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(error);
        }
    }

    private void refreshForecast() {
        try {
            PageResponse<ForecastResponse> result = forecastClient.history(
                    projectId,
                    activeRange,
                    PageQuery.of(forecastPage, pageSize.getValue(), sort.getValue().apiSort())
            );
            if (forecastPage > 0 && forecastPage >= result.totalPages()) {
                forecastPage = Math.max(0, result.totalPages() - 1);
                refreshForecast();
                return;
            }
            forecastGrid.setItems(result.content() == null ? List.of() : result.content());
            updatePager(result.totalElements(), result.totalPages(), forecastPage);
        } catch (RuntimeException error) {
            forecastGrid.setItems(List.of());
            pagerInfo.setText("Не удалось загрузить историю прогнозов");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(error);
        }
    }

    private void updatePager(long count, int totalPages, int page) {
        pagerInfo.setText(count == 0 ? "Сохранённых записей нет"
                : "Записей: " + count + " · страница " + (page + 1) + " из " + totalPages);
        previous.setEnabled(page > 0);
        next.setEnabled(page < totalPages - 1);
    }

    private enum HistorySort {
        DATE_DESC("Дата (сначала новые)", "reportDate,desc"),
        DATE_ASC("Дата (сначала старые)", "reportDate,asc");

        private final String label;
        private final String apiSort;

        HistorySort(String label, String apiSort) {
            this.label = label;
            this.apiSort = apiSort;
        }
        String label() { return label; }
        String apiSort() { return apiSort; }
    }
}
