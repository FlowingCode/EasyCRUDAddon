[![Published on Vaadin Directory](https://img.shields.io/badge/Vaadin%20Directory-published-00b4f0.svg)](https://vaadin.com/directory/component/easy-crud-add-on)
[![Stars on vaadin.com/directory](https://img.shields.io/vaadin-directory/star/easy-crud-add-on.svg)](https://vaadin.com/directory/component/easy-crud-add-on)
[![Build Status](https://github.com/FlowingCode/EasyCRUDAddon/actions/workflows/maven.yml/badge.svg)](https://github.com/FlowingCode/EasyCRUDAddon/actions/workflows/maven.yml)
[![Maven Central](https://img.shields.io/maven-central/v/com.flowingcode.vaadin.addons/easy-crud-addon)](https://mvnrepository.com/artifact/com.flowingcode.vaadin.addons/easy-crud-addon)
[![Javadoc](https://img.shields.io/badge/javadoc-00b4f0)](https://javadoc.flowingcode.com/artifact/com.flowingcode.vaadin.addons/easy-crud-addon)

# Easy CRUD Add-on

A complete CRUD (search, create, edit and delete) for any bean type, built from one constructor call on top of [Easy Form](https://github.com/FlowingCode/EasyFormAddon) and [Easy Grid](https://github.com/FlowingCode/EasyGridAddon).

## Features

* Search view with a filter form generated from a filter bean, and a sortable, lazy-loaded grid of the results
* Create and edit in a dialog with a form generated from the entity
* Edit and delete row actions, with a confirmation before deleting
* Persistence through a single `CrudService` interface
* Optional BackendCore integration, where the filter describes its own query
* Before and after save and delete events, cancellable before the operation
* Customizable error handling
* Internationalization of buttons, tooltips and dialog titles
* Three-state (any / yes / no) filter for `Boolean` properties
* Optional collapsible filter area
* Replaceable search view layout and entity dialog
* Full access to the underlying forms, grid and actions for further customization

## Online demo

[Online demo here](http://addonsv24.flowingcode.com/easy-crud)

## Download release

[Available in Vaadin Directory](https://vaadin.com/directory/component/easy-crud-add-on)

### Maven install

Add the following dependencies in your pom.xml file:

```xml
<dependency>
   <groupId>com.flowingcode.vaadin.addons</groupId>
   <artifactId>easy-crud-addon</artifactId>
   <version>X.Y.Z</version>
</dependency>
```
<!-- the above dependency should be updated with latest released version information -->

Release versions are available from Maven Central repository. SNAPSHOT versions are published to [GitHub Packages](https://github.com/FlowingCode/EasyCRUDAddon/packages) (`https://maven.pkg.github.com/FlowingCode/EasyCRUDAddon`), which requires authenticating with a GitHub token that has the `read:packages` scope.

## Building and running demo

- git clone repository
- mvn clean install jetty:run

To see the demo, navigate to http://localhost:8080/

## Release notes

See [here](https://github.com/FlowingCode/EasyCRUDAddon/releases)

## Issue tracking

The issues for this add-on are tracked on its github.com page. All bug reports and feature requests are appreciated. 

## Contributions

Contributions are welcome. There are two primary ways you can contribute: by reporting issues or by submitting code changes through pull requests. To ensure a smooth and effective process for everyone, please follow the guidelines below for the type of contribution you are making.

#### 1. Reporting Bugs and Requesting Features

Creating an issue is a highly valuable contribution. If you've found a bug or have an idea for a new feature, this is the place to start.

* Before creating an issue, please check the existing issues to see if your topic is already being discussed.
* If not, create a new issue, choosing the right option: "Bug Report" or "Feature Request". Try to keep the scope minimal but as detailed as possible.

> **A Note on Bug Reports**
> 
> Please complete all the requested fields to the best of your ability. Each piece of information, like the environment versions and a clear description, helps us understand the context of the issue.
> 
> While all details are important, the **[minimal, reproducible example](https://stackoverflow.com/help/minimal-reproducible-example)** is the most critical part of your report. It's essential because it removes ambiguity and allows our team to observe the problem firsthand, exactly as you are experiencing it.

#### 2. Contributing Code via Pull Requests

As a first step, please refer to our [Development Conventions](https://github.com/FlowingCode/DevelopmentConventions) page to find information about Conventional Commits & Code Style requirements.

Then, follow these steps for creating a contribution:
 
- Fork this project.
- Create an issue to this project about the contribution (bug or feature) if there is no such issue about it already. Try to keep the scope minimal.
- Develop and test the fix or functionality carefully. Only include minimum amount of code needed to fix the issue.
- For commit message, use [Conventional Commits](https://github.com/FlowingCode/DevelopmentConventions/blob/main/conventional-commits.md) to describe your change.
- Send a pull request for the original project.
- Comment on the original issue that you have implemented a fix for it.

## License & Author

This add-on is distributed under Apache License 2.0. For license terms, see LICENSE.txt.

Easy CRUD Add-on is written by Flowing Code S.A.

# Developer Guide

## Getting started

`EasyCrud<T, F>` needs three things: the entity type `T`, a filter type `F` whose properties become the search fields, and a `CrudService<T, F>` that does the persistence.

```java
public class PersonFilter implements Serializable {
  private String firstName;
  private String lastName;
  private Boolean active; // null means "any"
  // getters and setters
}

EasyCrud<Person, PersonFilter> crud =
    new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());
add(crud);
```

This shows a filter form with one field per filter property, Search and Clear buttons, a New button, and a grid with one sortable column per entity property and Edit and Delete actions in each row.

### Implementing `CrudService`

The service is the only place that knows how entities are stored. A `null` filter property means the property is not constrained, and the sort orders carry entity property names.

```java
public class PersonService implements CrudService<Person, PersonFilter> {

  @Override
  public List<Person> find(PersonFilter filter, int offset, int limit,
      List<QuerySortOrder> sortOrders) {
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

### Using BackendCore (optional)

With [BackendCore](https://github.com/FlowingCode/backend-core), the filter can extend `BaseFilter` and describe its own query conditions with annotations, and `BackendCoreCrudServiceAdapter` turns an existing BackendCore `CrudService` into the service of the CRUD, so every operation runs through that service, with its validations, conversions and transactions. BackendCore is an optional dependency of the add-on, so add it to your project:

```xml
<dependency>
  <groupId>com.flowingcode.backend-core</groupId>
  <artifactId>backend-core-model</artifactId>
  <version>1.3.0</version>
</dependency>
<dependency>
  <groupId>com.flowingcode.backend-core</groupId>
  <artifactId>backend-core-business</artifactId>
  <version>1.3.0</version>
</dependency>
```

```java
@Getter
@Setter
public class PersonFilter extends BaseFilter implements Serializable {
  @Attribute("firstName") @Like(ignoreCase = true) private String firstName;
  @Attribute("birthDate") @From private LocalDate bornAfter;
  @Attribute("birthDate") @To private LocalDate bornBefore;
}

// personService is a BackendCore CrudService<Person, Long>
EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class,
    new BackendCoreCrudServiceAdapter<>(personService));
```

The entity must implement BackendCore's `Identifiable`, as `BaseEntity` does: `save` creates the entity with the `save` of the service when it has no id, and updates it with `update` otherwise. Then it returns the stored entity, read back with `findById`, so it has what the persistence layer set on it, for example a new `@Version`. The BackendCore service must implement the `BaseFilter` queries, as the services built on `CrudServiceMixin` or `ConversionCrudServiceMixin` do; Spring's `JpaCrudService` does not support them yet. The filter needs plain `void` setters: a chained setter (`@Accessors(chain = true)`) hides its property from the filter form.


### Customizing the forms, grid and actions

The parts of the CRUD are Easy Form, Easy Grid and Vaadin components, available through `getFilterForm()`, `getGrid()`, `getEntityForm()`, `getToolbar()`, `getCreateButton()`, `getEditAction()` and `getDeleteAction()`.

```java
crud.getFilterForm().setVisibleFields("firstName", "lastName");
crud.getGrid().hideColumns("id");
crud.getEntityForm().configureField("firstName").asRequired("First name is required");
crud.setDeleteConfirmation("Confirm deletion",
    person -> "Delete " + person.getFirstName() + "?");
```

Set the delete confirmation with `setDeleteConfirmation` rather than on the action itself, so that `setI18n` keeps it.

### Events and errors

```java
crud.addBeforeDeleteListener(e -> {
  if (Boolean.TRUE.equals(e.getBean().getActive())) {
    e.cancel();
  }
});
crud.addAfterSaveListener(e -> Notification.show(e.getBean().getFirstName() + " saved"));
crud.setErrorHandler((operation, bean, exception) ->
    Notification.show("Could not " + operation.name().toLowerCase() + ": " + exception.getMessage()));
```

### Internationalization

```java
crud.setI18n(new EasyCrudI18n()
    .setSearch("Buscar")
    .setClear("Limpiar")
    .setCreate("Nuevo")
    .setEdit("Editar")
    .setDelete("Eliminar"));
```

`EasyCrudI18n` also holds the labels of the `Boolean` filter, the titles of the dialog, the texts and buttons of the delete confirmation, the message of the default error handler, and the summary of the collapsible filter area. The Save and Cancel buttons of the dialog belong to the entity form, and are translated with `crud.getEntityForm().setI18n(...)`.

### Layout and dialog

By default, the New button sits at the right of the Search and Clear buttons of the filter form, above the grid. A `SearchViewFactory` arranges the filter form, the grid and the toolbar differently, and a `DialogFactory` builds the dialog that holds the entity form. The CRUD still handles Save and Cancel.

```java
crud.setSearchViewFactory((filterForm, grid, toolbar) -> {
  VerticalLayout layout = new VerticalLayout(toolbar, filterForm, grid);
  layout.setHorizontalComponentAlignment(Alignment.END, toolbar);
  return layout;
});

crud.setDialogFactory((entityForm, mode) -> {
  Dialog dialog = new Dialog(entityForm);
  dialog.setHeaderTitle(mode == CrudMode.CREATE ? "New person" : "Edit person");
  return dialog;
});
```

To let users hide the filters and give more room to the grid, make the filter area collapsible. The filter form is then shown inside a `Details` under a summary from `EasyCrudI18n` ("Filters" by default), in the place where the search view puts the form. With the default layout, the New button then moves out of the filter form to a row of its own between the filters and the grid, so that it stays visible while the filters are collapsed. The filter area starts opened, and the `Details` is available for further configuration:

```java
crud.setFilterCollapsible(true);
crud.getFilterDetails().setOpened(false); // start collapsed
```

## Special configuration when using Spring

By default, Vaadin Flow only includes `com/vaadin/flow/component` to be always scanned for UI components and views. For this reason, the add-on might need to be allowed in order to display correctly. 

To do so, just add `com.flowingcode` to the `vaadin.allowed-packages` property in `src/main/resources/application.properties`, like:

```
vaadin.allowed-packages = com.vaadin,org.vaadin,dev.hilla,com.flowingcode
```
 
More information on Spring scanning configuration [here](https://vaadin.com/docs/latest/integrations/spring/configuration/#configure-the-scanning-of-packages).
