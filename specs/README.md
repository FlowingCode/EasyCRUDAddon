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
│                         [+ New]               │
│  ┌─────────────────────────────────────────┐ │
│  │         Results Grid (EasyGrid)         │ │
│  │  Name     │ Email      │ Age │ Actions  │ │
│  │  John Doe │ john@...   │  30 │ ✎ 🗑    │ │
│  │  Jane Doe │ jane@...   │  28 │ ✎ 🗑    │ │
│  │  ...      │            │     │          │ │
│  └─────────────────────────────────────────┘ │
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

The CRUD uses **two separate `EasyForm` instances, over two different bean types**:

- **Filter Form**: an `EasyForm<F>` over a dedicated **filter bean**. The form has "Search" and "Clear" buttons instead of "Save"/"Cancel".
- **Entity Form**: an `EasyForm<T>` over the entity. Contains the fields needed for creating/editing. Supports full validation. Used inside a dialog.

#### 2.2.1 The filter type is required

`EasyCrud` does **not** filter over the entity type. Every consumer declares a filter class, and it is a mandatory constructor argument. There is no `F = T` convenience overload. Three reasons:

- **"No filter" has to be representable.** A filter property must be able to say *don't constrain this*, which is `null`. Filter properties are therefore boxed: `Integer age`, never `int age`, which would filter as `0`.
- **Filter criteria are not entity properties.** Ranges (`ageFrom`/`ageTo`, `dateFrom`/`dateTo`) and match-mode flags belong on a filter bean and have no place on the entity.
- **Searchable fields are declared, not guessed.** The filter bean states exactly what can be searched on, instead of the CRUD deriving a subset of entity properties.

```java
public class PersonFilter {
    private String firstName;
    private String lastName;
    private Integer ageFrom;     // boxed: null means "unconstrained"
    private Integer ageTo;
    // getters / setters
}
```

`EasyCrud` requires nothing of the filter class beyond a public no-arg constructor. It is an ordinary POJO, bound by Easy Form exactly as any other bean, and the core API never mentions any base class or annotation. Consumers on BackendCore can extend `BaseFilter` instead and let the optional integration in [§3.13](#313-backendcore-integration-optional) do the work — that is a choice, not a requirement.

### 2.3 Service Abstraction

`EasyCrud<T, F>` interacts with the data layer through a service interface, making it agnostic to the persistence mechanism. `T` is the entity type and `F` the filter type; turning `F` into a query is the service implementation's responsibility, and [§3.13](#313-backendcore-integration-optional) supplies a ready-made implementation for BackendCore.

## 3. API Design

Two conventions hold throughout, matching the sibling add-ons:

- **Every instance-level configuration method returns `this`**, as in `EasyForm` and `EasyColumn`. Accessors (`getGrid`, `getFilterForm`, …) return the thing asked for.
- **Every callback type is `Serializable`** — `SerializableConsumer`, `SerializableFunction`, `SerializablePredicate`, `ValueProvider`, or a named `@FunctionalInterface` extending `Serializable`. See [§5](#5-serialization).

`EasyCrud` does **not** re-export the configuration surface of the components it composes. There is no `setFilterProperties` / `setGridProperties` / `setFormProperties`: `EasyForm` already has `setVisibleFields(String...)` and `setFieldOrder(String...)`, and `EasyGrid` already has `addColumns(String...)`, `hideColumns(String...)` and `setColumnOrder(String...)`. Three parallel spellings of "restrict to these properties" would be one more than the family needs, so the accessors in [§3.5](#35-filter-form)–[§3.7](#37-entity-form-and-dialog) are the way in.

### 3.1 Component Type

```java
public class EasyCrud<T, F> extends Composite<VerticalLayout>
    implements HasSize, HasStyle, HasEnabled {
```

`EasyCrud` composes rather than extends its grid: `EasyGridComposite` is package-private and `EasyGrid` is final in practice, so the grid is held, not inherited. `T` is the entity type, `F` the filter type.

### 3.2 Service Interface — `CrudService<T, F>`

The consumer must provide an implementation of this interface:

```java
public interface CrudService<T, F> extends Serializable {

    /**
     * Find entities matching the given filter, with pagination and sorting.
     * @param filter the filter bean, populated from the filter form; never null,
     *               though any of its properties may be null, meaning "unconstrained"
     * @param offset the starting index
     * @param limit the maximum number of results
     * @param sortOrders the sort orders; each getSorted() is a bean property name
     * @return a list of matching entities
     */
    List<T> find(F filter, int offset, int limit, List<QuerySortOrder> sortOrders);

    /** Count entities matching the given filter, ignoring pagination. */
    int count(F filter);

    /** Save (create or update) an entity, returning the saved instance. */
    T save(T entity);

    /** Delete an entity. */
    void delete(T entity);
}
```

The interface names no persistence type and no base class. Paging and sorting are parameters rather than filter properties precisely so that `F` stays a plain bean — a filter type that already models them, such as BackendCore's `BaseFilter`, is served by [§3.13](#313-backendcore-integration-optional) instead.

**Sort keys are bean property names.** `EasyGridWrapper.createEasyColumn` sets each column's key from the property name and, when the column is sortable, calls `setSortProperty(propertyName)`. So every `QuerySortOrder.getSorted()` handed to `find` is a property name of `T`, and that is the contract implementors code against. A column added by `addColumn(Class, ValueProvider)` rather than by property name has no sort property and never appears in `sortOrders`.

### 3.3 Construction

```java
EasyCrud<Person, PersonFilter> crud =
    new EasyCrud<>(Person.class, PersonFilter.class, personCrudService);
add(crud);
```

Both class literals are required: `EasyForm` and `EasyGrid` each take a `Class` to introspect, and `EasyCrud` needs a no-arg constructor on `F` to build an empty filter.

There is no identifier type parameter. `EasyCrud` never addresses an entity by key — it holds the bean itself in every operation, and `save` / `delete` take that bean.

### 3.4 How the Grid Gets Its Data

`EasyCrud` binds the grid lazily, once, at construction. `EasyGridComposite` implements `HasLazyDataView<T, Void, GridLazyDataView<T>>`, so:

```java
grid.setItems(
    query -> service.find(filter(), query.getOffset(), query.getLimit(), query.getSortOrders())
                    .stream(),
    query -> service.count(filter()));
```

where `filter()` is the bean last committed by the filter form — initially a fresh `F`, never `null`. Pressing **Search** copies the values of the filter form into a fresh `F` and refreshes, so the filter a `CrudService` receives never changes afterwards; pressing **Clear** replaces it with a fresh `F` and refreshes.

```java
// Re-fetch from the service, keeping the current filter, page and sort order.
crud.refresh();
```

`refresh()` delegates to `getGrid().getLazyDataView().refreshAll()`. It runs automatically after a successful create, update or delete.

### 3.5 Filter Form

`getFilterForm()` returns the `EasyForm<F>` over the filter bean; everything `EasyForm` exposes applies.

```java
EasyForm<PersonFilter> filterForm = crud.getFilterForm();

filterForm.setVisibleFields("firstName", "lastName", "email", "active");

filterForm.configureField("firstName")
    .withLabel("Name")
    .withPlaceholder("Search by name...");
```

The Search and Clear buttons are `EasyForm`'s own save and cancel actions, relabelled. `EasyForm` renders its button bar only when `setSaveAction` / `setCancelAction` are set, and `EasyCrud` sets both — so the bar exists because the CRUD put it there, and the labels come from [§3.10](#310-internationalization) rather than from `EasyFormI18n` directly.

`crud.search()` does what the Search button does, so searching as the user types needs nothing more than Easy Form's own listener:

```java
crud.getFilterForm().addValueChangeListener(e -> crud.search());
crud.getFilterForm().setSaveButtonVisible(false);   // optional: no Search button
```

**Default components for filters.** Easy Form renders a `Boolean` as a checkbox, which cannot be `null`: left unchecked, it would filter by `false`, against [§2.2.1](#221-the-filter-type-is-required). So `EasyCrud` registers its own defaults on the filter form only, through Easy Form's per-instance `setComponentFactory`. A `Boolean` filter property is rendered as a three-state select — Any, Yes, No — where Any is `null`. The entity form keeps Easy Form's defaults. Further filter-specific defaults are added the same way.

A consumer overrides them as on any `EasyForm`, per type or per property:

```java
crud.getFilterForm().setComponentFactory(Boolean.class, () -> new RadioButtonGroup<>());
crud.getFilterForm().configureField("active").withComponent(new Checkbox());
```

A collapsible filter panel is a matter of layout, and belongs to [§3.11](#311-layout-and-dialog-customization)'s search view factory.

### 3.6 Grid

`getGrid()` returns the `EasyGrid<T>`.

```java
EasyGrid<Person> grid = crud.getGrid();

grid.addColumns("firstName", "lastName", "email", "age", "birthDate", "active");
grid.getColumn("firstName").setHeader("Name").setFrozen(true);
grid.getColumn("age").setTextAlign(ColumnTextAlign.END);
```

Formatting sits where Easy Grid puts it. Per **type**, for the whole grid:

```java
grid.typeConfiguration(LocalDate.class)
    .setFormatter(d -> d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
grid.typeConfiguration(Boolean.class)
    .setFormatter(b -> b ? "Active" : "Inactive");
```

Per **column**, overriding the type:

```java
grid.getColumn("birthDate")
    .as(LocalDate.class)
    .setFormatter(d -> d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
```

Resolution order between the two is Easy Grid's, documented in its `CONFIGURATION_RESOLUTION.md`; `EasyCrud` adds nothing and overrides nothing.

### 3.7 Entity Form and Dialog

`getEntityForm()` returns the `EasyForm<T>` used inside the dialog.

```java
EasyForm<Person> entityForm = crud.getEntityForm();

entityForm.setVisibleFields("firstName", "lastName", "email", "birthDate", "age", "address");
entityForm.configureField("email").asRequired("Email is required");
entityForm.configureField("firstName").asRequired("Name is required");
```

`EasyCrud` owns the form's save action: Save validates through the binder, calls `CrudService.save`, fires the [§3.9](#39-event-hooks) events, closes the dialog and refreshes. Cancel closes without saving. Setting `setSaveAction` or `setCancelAction` on the entity form yourself replaces that wiring and is not supported — use the event hooks, or [§3.11](#311-layout-and-dialog-customization)'s dialog factory.

Dialog titles come from [§3.10](#310-internationalization). Size, full-screen and any other presentation of the dialog belong to [§3.11](#311-layout-and-dialog-customization)'s dialog factory.

### 3.8 Actions

**Row actions.** Edit and Delete are `EasyRowAction<T>` instances on the grid, and are returned rather than hidden behind boolean switches. They are a pencil and a trash can whose text from [§3.10](#310-internationalization) is both their label and their tooltip. Both are marked `iconOnly`, so the inline buttons show only the icon, while the label names the action in the `DROPDOWN` and `CONTEXT_MENU` styles and is the accessible name of the inline button. `getEditAction().iconOnly(false)` shows the text next to the icon.

```java
crud.getEditAction().visibleWhen(person -> person.isEditableBy(currentUser()));

crud.getDeleteAction().enabledWhen(person -> !person.isProtected());
crud.setDeleteConfirmation("Confirm deletion",
    person -> "Delete " + person.getFirstName() + " " + person.getLastName() + "?");

crud.getDeleteAction().remove();   // drop the action entirely
```

The delete confirmation is set through `EasyCrud`, not directly on the action: `setDeleteConfirmation(String title, ValueProvider<T, String> messageProvider)` replaces the default one from [§3.10](#310-internationalization), and a `null` title gives a dialog without a heading. `EasyCrud` keeps the title and the message and builds the action's confirmation from them, together with the button texts of [§3.10](#310-internationalization), whenever they or the texts change. Easy Grid does not expose the confirmation an action holds, so this is how `EasyCrud` tells a custom confirmation from its default one. The confirmation is a Vaadin `ConfirmDialog`, which satisfies [§6](#6-accessibility)'s focus-trap requirement without any work here.

Additional row actions and their presentation pass straight through `HasRowActions`:

```java
crud.getGrid().addRowAction("Send Email", VaadinIcon.ENVELOPE, person -> emailService.send(person));
crud.getGrid().setRowActionsStyle(RowActionsStyle.DROPDOWN);   // or INLINE_BUTTONS, CONTEXT_MENU
crud.getGrid().setDefaultRowActionVariants(ButtonVariant.LUMO_SMALL);
```

**Toolbar.** The New button is the one CRUD operation that is not a row action. As `EasyForm` exposes its buttons through `getSaveButton()` and `getCancelButton()`, `EasyCrud` exposes the New button and the toolbar that holds it:

```java
crud.getCreateButton().setVisible(false);      // no New button

crud.getToolbar().add(new Button("Import", VaadinIcon.UPLOAD.create(), e -> showImportDialog()));
```

`getCreateButton()` returns the `Button`; `getToolbar()` returns the `HorizontalLayout` it sits in.

### 3.9 Event Hooks

Events extend `ComponentEvent<EasyCrud<T, F>>` and listeners are `ComponentEventListener`, so they are serializable and each `addXListener` returns a `Registration`.

Every event fires once the user has finished with the dialog or the confirmation, so the bean it carries is the one about to be, or just, saved or deleted. The save events carry the [§3.12](#312-modes) `CrudMode`, which tells a create from an update.

| Event | Cancellable | Fired |
|---|---|---|
| `BeforeSaveEvent<T, F>` | yes | after validation, before `save` |
| `AfterSaveEvent<T, F>` | no | after `save` returns |
| `BeforeDeleteEvent<T, F>` | yes | after confirmation, before `delete` |
| `AfterDeleteEvent<T, F>` | no | after `delete` returns |

```java
crud.addBeforeSaveListener(e -> {
    if (e.getMode() == CrudMode.CREATE) {
        e.getBean().setCreatedBy(currentUser());
    }
    e.getBean().setUpdatedBy(currentUser());
});
crud.addAfterSaveListener(e -> Notification.show("Saved: " + e.getBean()));

crud.addBeforeDeleteListener(e -> {
    if (!securityService.mayDelete(e.getBean())) {
        e.cancel();
        Notification.show("Not allowed");
    }
});
```

`cancel()` aborts the operation and leaves the dialog open where one is involved. For rules that depend only on the row, prefer `getDeleteAction().enabledWhen(...)` from [§3.8](#38-actions) — it disables the action instead of letting the user discover the refusal after confirming.

**Errors.** Any exception thrown by `CrudService` reaches a handler:

```java
@FunctionalInterface
public interface CrudErrorHandler<T> extends Serializable {
    void onError(CrudOperation operation, T bean, Exception exception);
}

crud.setErrorHandler((operation, bean, exception) ->
    Notification.show("Error during " + operation + ": " + exception.getMessage()));
```

`CrudOperation` is `FIND`, `COUNT`, `SAVE`, `DELETE`. The default handler logs and shows an error `Notification` with the [§3.10](#310-internationalization) error message; the dialog stays open on `SAVE` so the user's input is not lost.

The entity form writes into the bean before `BeforeSaveEvent` fires, so listeners see the new values. When the save is cancelled or `CrudService.save` throws, the writable properties of the bean are set back to their values from when the dialog opened, so the bean in the grid does not keep unsaved values.

### 3.10 Internationalization

Every user-visible string is on one object, as `EasyForm` does with `EasyFormI18n`:

```java
crud.setI18n(new EasyCrudI18n()
    .setSearch("Find")
    .setClear("Reset")
    .setCreate("Add Person")
    .setEdit("Edit")
    .setDelete("Remove")
    .setAny("Any")
    .setYes("Yes")
    .setNo("No")
    .setCreateDialogTitle("New Person")
    .setEditDialogTitle("Edit Person")
    .setDeleteConfirmationTitle("Confirm deletion")
    .setDeleteConfirmationMessage("Are you sure you want to delete this record?")
    .setDeleteConfirmationConfirm("Delete")
    .setDeleteConfirmationCancel("Cancel")
    .setErrorMessage("The operation could not be completed."));
```

`setSearch` / `setClear` are pushed into the filter form's `EasyFormI18n` save and cancel texts. `setEdit` / `setDelete` are the labels and tooltips of the [§3.8](#38-actions) row actions. `setAny` / `setYes` / `setNo` are the options of the [§3.5](#35-filter-form) three-state select for `Boolean` filters.

`setDeleteConfirmationTitle` / `setDeleteConfirmationMessage` are the default confirmation, used until `setDeleteConfirmation` sets a custom one, which then wins whether `setI18n` is called before or after. `setDeleteConfirmationConfirm` / `setDeleteConfirmationCancel` are the buttons of either, and `null` gives the default text, since a button needs one. `setErrorMessage` is the message of the default error handler of [§3.9](#39-event-hooks). A confirmation set directly with `getDeleteAction().withConfirmation(...)` bypasses this, and the next `setI18n` replaces it.

### 3.11 Layout and Dialog Customization

Layout and dialog presentation are not configured through setters on `EasyCrud`, but through two factory seams. Both are named interfaces, since no JDK functional type has the right arity:

```java
@FunctionalInterface
public interface DialogFactory<T> extends Serializable {
    Dialog createDialog(EasyForm<T> entityForm, CrudMode mode);
}

@FunctionalInterface
public interface SearchViewFactory<T, F> extends Serializable {
    Component createSearchView(EasyForm<F> filterForm, EasyGrid<T> grid, Component toolbar);
}

crud.setDialogFactory((entityForm, mode) -> {
    Dialog dialog = new Dialog();
    dialog.setHeaderTitle(mode == CrudMode.CREATE ? "New Person" : "Edit Person");
    dialog.add(entityForm);
    return dialog;
});

crud.setSearchViewFactory((filterForm, grid, toolbar) ->
    new VerticalLayout(filterForm, toolbar, grid));
```

The default search view is the one above: filter form, toolbar, grid. The factory covers what would otherwise be separate setters:

```java
// Toolbar below the grid
crud.setSearchViewFactory((filterForm, grid, toolbar) ->
    new VerticalLayout(filterForm, grid, toolbar));

// Collapsible filter panel
crud.setSearchViewFactory((filterForm, grid, toolbar) ->
    new VerticalLayout(new Details("Filters", filterForm), toolbar, grid));

// Dialog size
crud.setDialogFactory((entityForm, mode) -> {
    Dialog dialog = new Dialog(entityForm);
    dialog.setWidth("600px");
    return dialog;
});
```

A custom dialog factory is responsible for the dialog only. `EasyCrud` still owns the form's save and cancel wiring, so a factory that adds its own Save button must call `crud.save()` from it.

### 3.12 Modes

`CrudMode` tells the dialog factory which operation the dialog is for:

| Mode | Description |
|------|-------------|
| `CREATE` | Entity dialog open over a new bean |
| `EDIT` | Entity dialog open over an existing bean |

The dialog can also be driven from code, for instance from a custom button:

```java
crud.openCreateDialog();
crud.openEditDialog(person);
crud.save();          // what the dialog's Save button does
crud.closeDialog();
```

`save()` validates the entity form and, when it is valid, fires the [§3.9](#39-event-hooks) save events, calls `CrudService.save`, closes the dialog and refreshes. It does nothing when the dialog is not open or the form does not validate.

### 3.13 BackendCore Integration (optional)

BackendCore support is **optional and additive**. Nothing in [§3.1](#31-component-type)–[§3.12](#312-modes) refers to it, the core API compiles and runs without BackendCore on the classpath, and a consumer who does not use it never sees it. Everything that uses BackendCore lives in its own package, `com.flowingcode.vaadin.addons.easycrud.backendcore`, and a test checks that no other class imports it. It is declared `<optional>true</optional>` in `pom.xml`, so it is not transitive: consumers who want it add `backend-core-model` and `backend-core-business` themselves.

For consumers who do use it, `BaseFilter` is a better filter base than a bare POJO, because it already models what [§2.2.1](#221-the-filter-type-is-required) asks of a filter type — `@WhenNull` defaults to `Policy.SKIP`, so a null field emits no predicate, and two fields sharing one `@Attribute` with `@From` and `@To` become a bounded range. It also carries `firstResult`, `maxResult` and `orders`.

The add-on ships one class to bridge the two shapes: an adapter of a BackendCore business `CrudService<T, K>` (from `backend-core-business`), built with that service and nothing else. The consumer's BackendCore service keeps its validators, its business-to-persistence conversion and its transactions, and the adapter only translates each call:

```java
public class BackendCoreCrudServiceAdapter<T extends Identifiable<K>, K, F extends BaseFilter>
        implements CrudService<T, F> {

    private final com.flowingcode.backendcore.service.CrudService<T, K> service;

    public BackendCoreCrudServiceAdapter(com.flowingcode.backendcore.service.CrudService<T, K> service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public List<T> find(F filter, int offset, int limit, List<QuerySortOrder> sortOrders) {
        filter.setFirstResult(offset);
        filter.setMaxResult(limit);
        Map<String, Order> orders = new LinkedHashMap<>();
        sortOrders.forEach(o -> orders.put(o.getSorted(),
            o.getDirection() == SortDirection.DESCENDING ? Order.DESC : Order.ASC));
        filter.setOrders(orders);                     // replaces the orders of the last fetch
        return service.filter(filter);
    }

    @Override
    public int count(F filter) {
        filter.setFirstResult(null);                  // count is over the whole result set
        filter.setMaxResult(null);
        return Math.toIntExact(service.count(filter));
    }

    @Override
    public T save(T entity) {
        K id = entity.getId();
        if (id == null) {
            id = service.save(entity);                // creates, and returns the id
        } else {
            service.update(entity);
        }
        return service.findById(id).orElseThrow(...); // the stored entity
    }

    @Override
    public void delete(T entity) {
        service.delete(entity);
    }
}
```

Two details it exists to get right, and which a hand-written service would have to repeat: `addOrder` accumulates into the filter's orders, so the orders are replaced with `setOrders` on each fetch rather than appended to; and the paging bounds are cleared before `count`, since a count constrained by `maxResult` is not a count. The filter it changes is the copy that `EasyCrud` hands to the service ([§3.4](#34-how-the-grid-gets-its-data)), never the one the filter form is bound to.

Easy CRUD has one `save`, while BackendCore splits it into `save`, which creates the entity and returns its id, and `update`, which returns nothing. The adapter tells them apart by the id of the entity, so the entity type must implement BackendCore's `Identifiable<K>`, as `BaseEntity` does: no id means a new entity. Either way `save` then reads the stored entity back with `findById`: returning the instance it was given would lose what the persistence layer set on the stored one, such as a generated id or a `@Version`, and the next edit of that row would then fail.

The adapter opens no transactions. Each call to the BackendCore service runs in the transaction of that service, as its `@Transactional` methods declare: the mixins of `backend-core-business-impl` mark every operation `@Transactional(REQUIRED)`, and a container such as Spring applies it. The demo has no container, so its service opens the transactions itself.

A consumer then only builds the adapter over its service:

```java
new EasyCrud<>(Person.class, PersonFilter.class, new BackendCoreCrudServiceAdapter<>(personService));
```

The BackendCore service must implement the `BaseFilter` overloads of `QueryService.filter` and `count`, added in backend-core 1.3.0: the defaults in `QueryService` throw `UnsupportedOperationException`, and `ConversionQueryServiceMixin` (and so `QueryServiceMixin`, `CrudServiceMixin` and `ConversionCrudServiceMixin`) implements them by delegating to the `QueryDao`. Spring's `JpaCrudService` does not implement them yet, so it cannot be adapted. Filter-to-query translation never appears here: `BaseFilterJpaProcessor` reflects over the annotated fields and builds the `CriteriaQuery` inside BackendCore.

Two requirements on the filter subclass:

- **Plain `void` setters.** `BaseFilter` declares chained setters, which Vaadin's `BeanPropertySet` does not see as setters, so `firstResult`, `maxResult` and `orders` are read-only properties: the filter form does not show them, and the copy of [§3.4](#34-how-the-grid-gets-its-data) does not carry them over. The same would hide the subclass's own properties, so the subclass must use ordinary setters (Lombok's `@Setter` without `@Accessors(chain = true)`).
- **`implements Serializable`**, like any filter ([§5](#5-serialization)).

## 4. Complete Usage Examples

### 4.1 Minimal CRUD

```java
public class PersonFilter {
    private String firstName;
    private String lastName;
    private Integer age;     // boxed: null means "any age"
    // getters / setters
}

EasyCrud<Person, PersonFilter> crud =
    new EasyCrud<>(Person.class, PersonFilter.class, personCrudService);
add(crud);
```

A filter class plus one constructor call produce a fully functional CRUD with:
- All filter bean properties as filter fields
- All entity properties as grid columns (sortable)
- Create, Edit and Delete actions, Delete confirmed
- Labels derived from property names

### 4.2 Customized CRUD

```java
EasyCrud<Person, PersonFilter> crud =
    new EasyCrud<>(Person.class, PersonFilter.class, personCrudService);

// Filter form: search by name and email only
crud.getFilterForm().setVisibleFields("firstName", "lastName", "email");
crud.getFilterForm().configureField("firstName").withPlaceholder("Search by name...");

// Grid: columns and formatting
crud.getGrid().addColumns("firstName", "lastName", "email", "age", "birthDate", "active");
crud.getGrid().getColumn("age").setTextAlign(ColumnTextAlign.END);
crud.getGrid().typeConfiguration(LocalDate.class)
    .setFormatter(d -> d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
crud.getGrid().typeConfiguration(Boolean.class)
    .setFormatter(b -> b ? "Active" : "Inactive");

// Entity form
crud.getEntityForm().setVisibleFields(
    "firstName", "lastName", "email", "birthDate", "age", "address", "active");
crud.getEntityForm().configureField("firstName").asRequired("Name is required");
crud.getEntityForm().configureField("email").asRequired("Email is required");

// Actions
crud.setDeleteConfirmation("Confirm deletion",
    person -> "Delete " + person.getFirstName() + " " + person.getLastName() + "?");
crud.addAfterSaveListener(e ->
    Notification.show(e.getBean().getFirstName() + " saved"));

add(crud);
```

### 4.3 Implementing `CrudService`

The service is the only place that knows the persistence mechanism. It reads the filter's
properties, applies paging and sorting, and returns entities:

```java
public class PersonCrudService implements CrudService<Person, PersonFilter> {

    private final PersonRepository repository;

    @Override
    public List<Person> find(PersonFilter filter, int offset, int limit,
                             List<QuerySortOrder> sortOrders) {
        // sortOrders carry Person property names; see 3.2
        return repository.search(toQuery(filter), offset, limit, toSort(sortOrders));
    }

    @Override
    public int count(PersonFilter filter) {
        return repository.count(toQuery(filter));
    }

    @Override
    public Person save(Person entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Person entity) {
        repository.delete(entity);
    }
}
```

`toQuery` is the consumer's own translation, and a null property means "unconstrained".

### 4.4 The Same CRUD on BackendCore

With [§3.13](#313-backendcore-integration-optional)'s optional adapter, the filter carries its own criteria and the service
is an existing BackendCore service, adapted with one constructor:

```java
@Getter
@Setter
public class PersonFilter extends BaseFilter implements Serializable {
    @Attribute("firstName") @Like(ignoreCase = true) private String firstName;
    @Attribute("birthDate") @From                    private LocalDate bornAfter;
    @Attribute("birthDate") @To                      private LocalDate bornBefore;
}

CrudService<Person, PersonFilter> service =
    new BackendCoreCrudServiceAdapter<>(personService);  // a BackendCore CrudService<Person, Long>
```

The view code is identical either way — `EasyCrud` is constructed the same, and nothing in
[§4.2](#42-customized-crud) changes.

## 5. Serialization

`EasyCrud<T, F>` and all its sub-components must be fully serializable for Vaadin session persistence. That extends to everything the consumer hands over: `CrudService<T, F>` is declared `Serializable`, the entity bean must be, and every callback seam in [§3](#3-api-design) is a `Serializable` functional type.

A plain filter POJO must be made `Serializable` by its author, like any other bean held in the session.

A `BaseFilter` subclass is no different: `BaseFilter` itself does not implement `Serializable`, so the subclass declares it. Java serialization then keeps the subclass's own properties and re-creates the `BaseFilter` part with its no-arg constructor, which loses `firstResult`, `maxResult` and `orders`. That is harmless here, since [§3.13](#313-backendcore-integration-optional)'s `BackendCoreCrudServiceAdapter` sets all three on every query. The adapter holds the BackendCore service it adapts, so that service must be serializable too, or keep what is not, such as a DAO or an `EntityManager`, in a `transient` field or look it up when needed, as with any service.

## 6. Accessibility

- The search view and entity dialog must be fully keyboard-navigable.
- Focus must be managed correctly when opening/closing the entity dialog.
- The delete confirmation dialog must trap focus. This comes from Easy Grid: `EasyRowAction.withConfirmation` is backed by Vaadin's `ConfirmDialog`, so it is satisfied by using that rather than by anything implemented here.
- All buttons and actions must have descriptive labels for screen readers.

## 7. Dependencies

- **Easy Form Add-on** 1.0.0 or later — filter form and entity form.
- **Easy Grid Add-on** 1.3.0 or later — results grid and row actions. 1.2.0 added custom button texts in a row action confirmation, `EasyRowAction.withConfirmation(String, ValueProvider, String, String)` ([EasyGridAddon#22](https://github.com/FlowingCode/EasyGridAddon/issues/22)), which [§3.10](#310-internationalization) needs for the delete confirmation buttons. 1.3.0 added `EasyRowAction.label` and `iconOnly` ([EasyGridAddon#26](https://github.com/FlowingCode/EasyGridAddon/issues/26)), which [§3.8](#38-actions) needs for row action labels that follow `setI18n`.
- Vaadin Flow 24.10.8 or later — the highest of the two dependencies' pins.
- **BackendCore** (`com.flowingcode.backend-core:backend-core-model` and `backend-core-business`) 1.3.0 or later, **optional**, `<optional>true</optional>`, required only by [§3.13](#313-backendcore-integration-optional). Not transitive: consumers who want it declare it themselves, and everyone else builds without it. 1.2.0 added `BaseFilter` and the `BaseFilter` overloads of `QueryDao` ([backend-core#115](https://github.com/FlowingCode/backend-core/pull/115)), and 1.3.0 added them to the business `QueryService`. The tests and the demo also use `backend-core-business-impl`, `backend-core-data-impl`, Hibernate and H2: in test scope, and in compile scope only in the `demo-war` profile, which packages the demo as a WAR. The add-on jar never depends on them.
- Lombok (per Flowing Code convention for new add-ons)

## 8. Non-Goals (Out of Scope)

- Built-in routing / URL-based navigation between CRUD views
- Multi-entity CRUD (one `EasyCrud` instance = one entity type)
- Bulk edit operations
- Audit logging (the consumer is responsible for audit trails)
- Complex search with OR/AND query builders (simple property matching only)
- Grid export (deferred; it has to exist in Easy Grid before it can be exposed here)
