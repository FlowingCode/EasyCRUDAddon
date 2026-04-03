# Easy CRUD Add-on — Specification

## 1. Overview

The Easy CRUD Add-on is a Vaadin Flow component that provides a complete CRUD (Create, Read, Update, Delete) interface for any Java POJO. It composes the **Easy Form Add-on** and the **Easy Grid Add-on** to deliver a two-view experience:

1. **Search View** — A filter form at the top and a filtered data grid at the bottom.
2. **Entity Dialog** — A dialog containing a form for creating or editing an entity.

The add-on is designed for easy integration with BackendCore (or any service layer) to build a fully functional CRUD with only a few lines of code, while remaining fully customizable.

## 2. Core Concepts

### 2.1 Two-View Architecture

```
┌─────────────────────────────────────────────┐
│              Search View                     │
│  ┌─────────────────────────────────────────┐ │
│  │         Filter Form (EasyForm)          │ │
│  │  [First Name] [Last Name] [Search] [X]  │ │
│  └─────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────┐ │
│  │         Results Grid (EasyGrid)         │ │
│  │  Name     │ Email      │ Age │ Actions  │ │
│  │  John Doe │ john@...   │  30 │ ✎ 🗑    │ │
│  │  Jane Doe │ jane@...   │  28 │ ✎ 🗑    │ │
│  │  ...      │            │     │          │ │
│  └─────────────────────────────────────────┘ │
│                         [+ New] [Export]      │
└─────────────────────────────────────────────┘

┌─────────────────────────────────────────────┐
│           Entity Dialog (modal)              │
│  ┌─────────────────────────────────────────┐ │
│  │         Entity Form (EasyForm)          │ │
│  │  First Name: [________]                 │ │
│  │  Last Name:  [________]                 │ │
│  │  Email:      [________]                 │ │
│  │  ...                                    │ │
│  │           [Save] [Cancel]               │ │
│  └─────────────────────────────────────────┘ │
└─────────────────────────────────────────────┘
```

### 2.2 Filter Form vs Entity Form

The CRUD uses **two separate `EasyForm` configurations**:

- **Filter Form**: Contains a subset of fields used for searching/filtering. Fields are never required. The form has "Search" and "Clear" buttons instead of "Save"/"Cancel".
- **Entity Form**: Contains the fields needed for creating/editing an entity. Supports full validation. Used inside a dialog.

### 2.3 Service Abstraction

`EasyCrud<T, ID>` interacts with the data layer through a service interface, making it agnostic to the persistence mechanism.

## 3. API Design

### 3.1 Service Interface — `CrudService<T, ID>`

The consumer must provide an implementation of this interface:

```java
public interface CrudService<T, ID> {

    /**
     * Find entities matching the given filter, with pagination and sorting.
     * @param filter the filter bean (populated from the filter form, nullable)
     * @param offset the starting index
     * @param limit the maximum number of results
     * @param sortOrders the sort orders
     * @return a list of matching entities
     */
    List<T> find(T filter, int offset, int limit, List<QuerySortOrder> sortOrders);

    /**
     * Count entities matching the given filter.
     */
    int count(T filter);

    /**
     * Save (create or update) an entity.
     * @return the saved entity
     */
    T save(T entity);

    /**
     * Delete an entity.
     */
    void delete(T entity);
}
```

### 3.2 BackendCore Integration

For projects using BackendCore, a single-line integration should be possible:

```java
// BackendCore provides a service that implements CrudService<T, ID>
// The integration adapter makes it trivial:
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, backendCorePersonService);
add(crud);
```

A `BackendCoreCrudServiceAdapter<T, ID>` can wrap a BackendCore service into the `CrudService` interface, handling filter-to-query translation, pagination, and sorting.

### 3.3 Construction

```java
// Minimal usage with CrudService
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, personCrudService);
add(crud);

// With explicit ID type
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, Long.class, personCrudService);
add(crud);
```

### 3.4 Filter Form Configuration

```java
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, personCrudService);

// Define which fields appear in the filter form
crud.setFilterProperties("firstName", "lastName", "email", "isActive");

// Customize filter fields
crud.getFilterForm().getField("firstName")
    .withLabel("Name")
    .withPlaceholder("Search by name...");

// Custom filter button label
crud.setSearchButtonText("Find");

// Auto-search on field change (no explicit search button click needed)
crud.setAutoSearch(true);

// Collapsible filter form (starts collapsed or expanded)
crud.setFilterCollapsible(true);
crud.setFilterCollapsed(false);

// Access the underlying EasyForm for full customization
EasyForm<Person> filterForm = crud.getFilterForm();
```

### 3.5 Grid Configuration

```java
// Define which columns appear in the grid
crud.setGridProperties("firstName", "lastName", "email", "age", "isActive");

// Customize grid columns
crud.getGrid().getColumnConfig("firstName").withHeader("Name").withFrozen(true);
crud.getGrid().getColumnConfig("age").withTextAlign(ColumnTextAlign.END);

// Enable export
crud.getGrid().enableExport();

// Access the underlying EasyGrid for full customization
EasyGrid<Person> grid = crud.getGrid();
```

### 3.6 Entity Form Configuration (Create/Edit Dialog)

```java
// Define which fields appear in the create/edit form
crud.setFormProperties("firstName", "lastName", "email", "birthDate", "age", "address");

// Customize entity form fields
crud.getEntityForm().getField("email").asRequired("Email is required");
crud.getEntityForm().getField("firstName").asRequired("Name is required");

// Customize dialog
crud.setCreateDialogTitle("New Person");
crud.setEditDialogTitle("Edit Person");
crud.setDialogWidth("600px");

// Access the underlying EasyForm for full customization
EasyForm<Person> entityForm = crud.getEntityForm();
```

### 3.7 CRUD Actions Configuration

```java
// Enable/disable specific CRUD operations
crud.setCreateEnabled(true);    // Shows "New" button (default: true)
crud.setUpdateEnabled(true);    // Shows "Edit" action per row (default: true)
crud.setDeleteEnabled(true);    // Shows "Delete" action per row (default: true)

// Customize action labels
crud.setCreateButtonText("Add Person");
crud.setEditActionText("Edit");
crud.setDeleteActionText("Remove");

// Confirmation for delete
crud.setDeleteConfirmation("Are you sure you want to delete {name}?");
crud.setDeleteConfirmation(person ->
    "Are you sure you want to delete " + person.getFirstName() + " " + person.getLastName() + "?"
);

// Custom actions on the grid (additional row actions)
crud.getGrid().addRowAction("Send Email", VaadinIcon.ENVELOPE, person -> {
    emailService.send(person);
});

// Custom toolbar buttons (next to the "New" button)
crud.addToolbarButton("Import", VaadinIcon.UPLOAD, () -> {
    showImportDialog();
});
```

### 3.8 Event Hooks

```java
// Before/after create
crud.addBeforeCreateListener(event -> {
    // Pre-populate defaults for new entity
    event.getBean().setCreatedBy(getCurrentUser());
});

crud.addAfterCreateListener(event -> {
    Notification.show("Created: " + event.getBean());
});

// Before/after update
crud.addBeforeUpdateListener(event -> {
    event.getBean().setUpdatedBy(getCurrentUser());
});

crud.addAfterUpdateListener(event -> {
    Notification.show("Updated successfully");
});

// Before/after delete (before can cancel)
crud.addBeforeDeleteListener(event -> {
    if (event.getBean().isProtected()) {
        event.cancel();
        Notification.show("Cannot delete a protected entity");
    }
});

crud.addAfterDeleteListener(event -> {
    Notification.show("Deleted successfully");
});

// Error handling
crud.setErrorHandler((operation, entity, exception) -> {
    Notification.show("Error during " + operation + ": " + exception.getMessage());
});
```

### 3.9 Layout Customization

```java
// Toolbar position
crud.setToolbarPosition(ToolbarPosition.TOP);    // Above the grid (default)
crud.setToolbarPosition(ToolbarPosition.BOTTOM);  // Below the grid

// Full-screen dialog
crud.setDialogFullScreen(true);

// Custom dialog factory (complete control over the dialog)
crud.setDialogFactory((entityForm, mode) -> {
    Dialog dialog = new Dialog();
    dialog.setHeaderTitle(mode == CrudMode.CREATE ? "New Person" : "Edit Person");
    dialog.add(entityForm);
    // ... custom layout
    return dialog;
});

// Custom layout for the search view
crud.setSearchViewFactory((filterForm, grid, toolbar) -> {
    VerticalLayout layout = new VerticalLayout();
    layout.add(filterForm, toolbar, grid);
    return layout;
});
```

### 3.10 CRUD Modes

The CRUD operates in different modes:

| Mode | Description |
|------|-------------|
| `VIEW` | Default mode — filter form + grid visible |
| `CREATE` | Entity dialog open for creating a new entity |
| `EDIT` | Entity dialog open for editing an existing entity |

```java
// Programmatic mode switching
crud.openCreateDialog();
crud.openEditDialog(person);
crud.closeDialog();

// Listen for mode changes
crud.addModeChangeListener(event -> {
    // event.getMode(), event.getBean()
});
```

## 4. Complete Usage Examples

### 4.1 Minimal CRUD

```java
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, personCrudService);
add(crud);
```

This single line produces a fully functional CRUD with:
- All POJO fields as filter fields
- All POJO fields as grid columns (sortable)
- Create, Edit, Delete actions
- Auto-generated labels from property names

### 4.2 Customized CRUD

```java
EasyCrud<Person, Long> crud = new EasyCrud<>(Person.class, personCrudService);

// Filter form: only search by name and email
crud.setFilterProperties("firstName", "lastName", "email");

// Grid: show specific columns
crud.setGridProperties("firstName", "lastName", "email", "age", "birthDate", "isActive");
crud.getGrid().getColumnConfig("birthDate").withDateFormat("dd/MM/yyyy");
crud.getGrid().getColumnConfig("isActive").withBooleanLabels("Active", "Inactive");
crud.getGrid().enableExport();

// Entity form: configure fields for create/edit
crud.setFormProperties("firstName", "lastName", "email", "birthDate", "age", "address", "isActive");
crud.getEntityForm().getField("firstName").asRequired("Name is required");
crud.getEntityForm().getField("email").asRequired("Email is required");

// Actions
crud.setDeleteConfirmation(person ->
    "Delete " + person.getFirstName() + " " + person.getLastName() + "?"
);
crud.addAfterCreateListener(event ->
    Notification.show(event.getBean().getFirstName() + " created")
);

add(crud);
```

### 4.3 BackendCore Integration

```java
// Assuming a BackendCore-based PersonService
EasyCrud<Person, Long> crud = new EasyCrud<>(
    Person.class,
    new BackendCoreCrudServiceAdapter<>(personBackendCoreService)
);

crud.setFilterProperties("firstName", "lastName");
crud.setGridProperties("firstName", "lastName", "email", "age");
crud.setFormProperties("firstName", "lastName", "email", "birthDate", "age");

add(crud);
```

## 5. Serialization

`EasyCrud<T, ID>` and all its sub-components must be fully serializable for Vaadin session persistence.

## 6. Accessibility

- The search view and entity dialog must be fully keyboard-navigable.
- Focus must be managed correctly when opening/closing the entity dialog.
- The delete confirmation dialog must trap focus.
- All buttons and actions must have descriptive labels for screen readers.

## 7. Dependencies

- **Easy Form Add-on** (for filter form and entity form)
- **Easy Grid Add-on** (for results grid)
- **Grid Exporter Add-on** (transitive, via Easy Grid)
- Vaadin Flow (24.x)
- Lombok (per Flowing Code convention for new add-ons)

## 8. Non-Goals (Out of Scope)

- Built-in routing / URL-based navigation between CRUD views
- Multi-entity CRUD (one `EasyCrud` instance = one entity type)
- Bulk edit operations
- Audit logging (the consumer is responsible for audit trails)
- Complex search with OR/AND query builders (simple property matching only)
