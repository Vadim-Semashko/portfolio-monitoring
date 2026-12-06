package com.example.portfolioui.view.admin;

import com.example.portfolioui.view.MainLayout;
import com.example.portfolioui.client.UserApiClient;
import com.example.portfolioui.client.query.PageQuery;
import com.example.portfolioui.dto.common.PageResponse;
import com.example.portfolioui.dto.user.UserResponse;
import com.example.portfolioui.dto.user.UserRole;
import com.example.portfolioui.security.ApiUserPrincipal;
import com.example.portfolioui.ui.UiNotifications;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

@Route(value = "admin/users", layout = MainLayout.class)
@PageTitle("Пользователи | Мониторинг портфеля проектов")
@RolesAllowed("ADMIN")
public class AdminUsersView extends VerticalLayout {

    private final UserApiClient users;
    private final UiNotifications notifications;
    private final AuthenticationContext authenticationContext;
    private final String currentUsername;

    private final Grid<UserResponse> grid = new Grid<>(UserResponse.class, false);
    private final TextField search = new TextField("Поиск");
    private final ComboBox<UserRole> roleFilter = new ComboBox<>("Роль");
    private final ComboBox<Boolean> activeFilter = new ComboBox<>("Статус");
    private final ComboBox<SortOption> sort = new ComboBox<>("Сортировка");
    private final ComboBox<Integer> pageSize = new ComboBox<>("На странице");
    private final Span pageInfo = new Span();
    private final Button previous = new Button("Назад");
    private final Button next = new Button("Далее");

    private int pageIndex;

    public AdminUsersView(
            UserApiClient users,
            UiNotifications notifications,
            AuthenticationContext authenticationContext
    ) {
        this.users = users;
        this.notifications = notifications;
        this.authenticationContext = authenticationContext;
        this.currentUsername = authenticationContext.getAuthenticatedUser(ApiUserPrincipal.class)
                .orElseThrow().username();

        addClassName("directory-view");
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(buildHeader(), buildFilters());
        configureGrid();
        add(grid, buildPager());
        expand(grid);
        load();
    }

    private HorizontalLayout buildHeader() {
        H2 title = new H2("Пользователи");
        title.getStyle().set("margin", "0");
        Paragraph description = new Paragraph(
                "Учётные записи, роли и доступ к системе."
        );
        description.getStyle().set("margin", "0");
        VerticalLayout heading = new VerticalLayout(title, description);
        heading.setPadding(false);
        heading.setSpacing(false);

        Button create = new Button("Новый пользователь", event -> openCreateDialog());
        create.setIcon(VaadinIcon.PLUS.create());
        create.getElement().getThemeList().add("primary");
        Button refresh = new Button("Обновить", VaadinIcon.REFRESH.create(), event -> load());

        HorizontalLayout actions = new HorizontalLayout(create, refresh);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.setWrap(true);

        HorizontalLayout header = new HorizontalLayout(heading, actions);
        header.setWidthFull();
        header.addClassName("directory-header");
        header.expand(heading);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setWrap(true);
        return header;
    }

    private HorizontalLayout buildFilters() {
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setPlaceholder("Логин, ФИО или почта");
        search.setClearButtonVisible(true);
        search.setMaxLength(100);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setValueChangeTimeout(450);
        search.setWidth("280px");

        roleFilter.setItems(UserRole.values());
        roleFilter.setItemLabelGenerator(UserLabels::role);
        roleFilter.setClearButtonVisible(true);
        roleFilter.setWidth("230px");

        activeFilter.setItems(Boolean.TRUE, Boolean.FALSE);
        activeFilter.setItemLabelGenerator(UserLabels::status);
        activeFilter.setClearButtonVisible(true);
        activeFilter.setWidth("180px");

        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::title);
        sort.setWidth("200px");
        sort.setValue(SortOption.USERNAME_ASC);

        pageSize.setItems(10, 20, 50, 100);
        pageSize.setWidth("145px");
        pageSize.setValue(20);

        search.addValueChangeListener(event -> resetAndLoad());
        roleFilter.addValueChangeListener(event -> resetAndLoad());
        activeFilter.addValueChangeListener(event -> resetAndLoad());
        sort.addValueChangeListener(event -> resetAndLoad());
        pageSize.addValueChangeListener(event -> resetAndLoad());

        HorizontalLayout filters = new HorizontalLayout(search, roleFilter, activeFilter, sort, pageSize);
        filters.setWidthFull();
        filters.addClassName("filter-panel");
        filters.setAlignItems(FlexComponent.Alignment.END);
        filters.setWrap(true);
        return filters;
    }

    private void configureGrid() {
        grid.setWidthFull();
        grid.addClassName("directory-grid");
        grid.setEmptyStateText("Пользователи не найдены. Измените фильтры или выполните обновление.");
        grid.setMinHeight("340px");
        grid.addColumn(UserResponse::username).setHeader("Логин").setAutoWidth(true);
        grid.addColumn(UserResponse::fullName).setHeader("ФИО").setAutoWidth(true);
        grid.addColumn(UserResponse::email).setHeader("Почта").setAutoWidth(true);
        grid.addColumn(user -> UserLabels.role(user.role())).setHeader("Роль").setAutoWidth(true);
        grid.addComponentColumn(user -> {
            Span status = new Span(UserLabels.status(user.active()));
            status.getElement().getThemeList().add("badge");
            status.getElement().getThemeList().add(Boolean.TRUE.equals(user.active()) ? "success" : "error");
            return status;
        }).setHeader("Статус").setAutoWidth(true);
        grid.addComponentColumn(this::rowActions).setHeader("Действия").setAutoWidth(true);
    }

    private HorizontalLayout rowActions(UserResponse user) {
        Button edit = new Button("Изменить", event -> openEditDialog(user));
        Button changeRole = new Button("Роль", event -> openRoleDialog(user));
        Button toggle = new Button(Boolean.TRUE.equals(user.active()) ? "Блокировать" : "Активировать",
                event -> confirmStatusChange(user));
        if (Boolean.TRUE.equals(user.active())) toggle.getElement().getThemeList().add("error");
        for (Button button : List.of(edit, changeRole, toggle)) {
            button.getElement().getThemeList().add("small");
            button.getElement().getThemeList().add("tertiary");
        }
        HorizontalLayout actions = new HorizontalLayout(edit, changeRole, toggle);
        actions.setPadding(false);
        actions.setSpacing(false);
        return actions;
    }

    private HorizontalLayout buildPager() {
        previous.addClickListener(event -> {
            if (pageIndex > 0) {
                pageIndex--;
                load();
            }
        });
        next.addClickListener(event -> {
            pageIndex++;
            load();
        });
        previous.setEnabled(false);
        next.setEnabled(false);

        HorizontalLayout pager = new HorizontalLayout(pageInfo, previous, next);
        pager.setAlignItems(FlexComponent.Alignment.CENTER);
        pager.setWidthFull();
        pager.addClassName("directory-pager");
        pager.expand(pageInfo);
        return pager;
    }

    private void resetAndLoad() {
        pageIndex = 0;
        load();
    }

    private void load() {
        try {
            PageResponse<UserResponse> result = users.find(
                    search.getValue().isBlank() ? null : search.getValue().trim(),
                    roleFilter.getValue(),
                    activeFilter.getValue(),
                    PageQuery.of(
                            pageIndex,
                            pageSize.getValue() == null ? 20 : pageSize.getValue(),
                            sort.getValue() == null ? SortOption.USERNAME_ASC.value() : sort.getValue().value()
                    )
            );

            if ((result.totalPages() == 0 && pageIndex > 0)
                    || (result.totalPages() > 0 && pageIndex >= result.totalPages())) {
                pageIndex = Math.max(0, result.totalPages() - 1);
                load();
                return;
            }
            grid.setEmptyStateText("Пользователи не найдены. Измените фильтры или выполните обновление.");
            grid.setItems(result.content() == null ? List.of() : result.content());
            pageInfo.setText(result.totalElements() == 0
                    ? "Пользователи не найдены"
                    : "Найдено: " + result.totalElements()
                    + " · страница " + (pageIndex + 1) + " из " + result.totalPages());
            previous.setEnabled(pageIndex > 0);
            next.setEnabled(result.totalPages() > 0 && pageIndex < result.totalPages() - 1);
        } catch (RuntimeException exception) {
            grid.setEmptyStateText("Не удалось загрузить пользователей. Попробуйте обновить данные.");
            grid.setItems(List.of());
            pageInfo.setText("Не удалось загрузить пользователей");
            previous.setEnabled(false);
            next.setEnabled(false);
            notifications.error(exception);
        }
    }

    private void openCreateDialog() {
        new UserFormDialog(users, notifications, null, this::load).open();
    }

    private void openEditDialog(UserResponse user) {
        new UserFormDialog(users, notifications, user, this::load).open();
    }

    private void openRoleDialog(UserResponse user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Смена роли: " + user.username());
        dialog.setWidth("450px");
        dialog.setMaxWidth("calc(100vw - 32px)");

        ComboBox<UserRole> selectedRole = new ComboBox<>("Новая роль");
        selectedRole.setItems(UserRole.values());
        selectedRole.setItemLabelGenerator(UserLabels::role);
        selectedRole.setValue(user.role());
        selectedRole.setWidthFull();

        Paragraph hint = new Paragraph(
                "Нельзя менять роль назначенного руководителя проекта или портфеля, "
                        + "а также последнего активного администратора."
        );
        dialog.add(selectedRole, hint);

        Button cancel = new Button("Отмена", event -> dialog.close());
        Button save = new Button("Сменить роль", event -> {
            UserRole newRole = selectedRole.getValue();
            if (newRole == null) {
                selectedRole.setInvalid(true);
                selectedRole.setErrorMessage("Выберите новую роль.");
                return;
            }
            if (newRole == user.role()) {
                dialog.close();
                return;
            }

            ConfirmDialog confirm = new ConfirmDialog();
            confirm.setHeader("Подтвердите смену роли");
            confirm.setText("Изменить роль «" + user.username() + "»: «"
                    + UserLabels.role(user.role()) + "» → «" + UserLabels.role(newRole) + "»?");
            confirm.setConfirmText("Подтвердить");
            confirm.setCancelable(true);
            confirm.setCancelText("Отмена");
            confirm.addConfirmListener(confirmed -> {
                try {
                    UserResponse updated = users.changeRole(user.id(), newRole);
                    dialog.close();
                    afterRoleOrStatusChange(updated, "Роль пользователя изменена.");
                } catch (RuntimeException exception) {
                    notifications.error(exception);
                }
            });
            confirm.open();
        });
        save.getElement().getThemeList().add("primary");
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void confirmStatusChange(UserResponse user) {
        boolean activate = !Boolean.TRUE.equals(user.active());
        String action = activate ? "активировать" : "заблокировать";

        ConfirmDialog confirm = new ConfirmDialog();
        confirm.setHeader(activate ? "Активация пользователя" : "Блокировка пользователя");
        confirm.setText("Вы действительно хотите " + action + " «" + user.username() + "»?"
                + (activate ? "" : " Назначенных руководителей и последнего активного администратора "
                + "заблокировать нельзя."));
        confirm.setConfirmText(activate ? "Активировать" : "Блокировать");
        confirm.setCancelable(true);
        confirm.setCancelText("Отмена");
        if (!activate) {
            confirm.setConfirmButtonTheme("error primary");
        }
        confirm.addConfirmListener(confirmed -> {
            try {
                UserResponse updated = users.changeStatus(user.id(), activate);
                afterRoleOrStatusChange(updated,
                        activate ? "Пользователь активирован." : "Пользователь заблокирован.");
            } catch (RuntimeException exception) {
                notifications.error(exception);
            }
        });
        confirm.open();
    }

    private void afterRoleOrStatusChange(UserResponse updated, String message) {
        notifications.success(message);
        if (currentUsername.equals(updated.username())
                && (updated.role() != UserRole.ADMIN || !Boolean.TRUE.equals(updated.active()))) {
            authenticationContext.logout();
            return;
        }
        load();
    }

    private enum SortOption {
        USERNAME_ASC("username,asc", "Логин А–Я"),
        USERNAME_DESC("username,desc", "Логин Я–А"),
        NAME_ASC("fullName,asc", "ФИО А–Я"),
        EMAIL_ASC("email,asc", "Почта А–Я"),
        ROLE_ASC("role,asc", "По роли"),
        STATUS_DESC("active,desc", "Сначала активные"),
        ID_DESC("id,desc", "Сначала новые");

        private final String value;
        private final String title;

        SortOption(String value, String title) {
            this.value = value;
            this.title = title;
        }

        String value() {
            return value;
        }

        String title() {
            return title;
        }
    }
}
