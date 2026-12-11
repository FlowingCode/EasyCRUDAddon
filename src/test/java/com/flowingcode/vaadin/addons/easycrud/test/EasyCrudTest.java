/*-
 * #%L
 * Easy CRUD Add-on
 * %%
 * Copyright (C) 2026 Flowing Code
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */
package com.flowingcode.vaadin.addons.easycrud.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.flowingcode.vaadin.addons.easycrud.CrudErrorHandler;
import com.flowingcode.vaadin.addons.easycrud.CrudMode;
import com.flowingcode.vaadin.addons.easycrud.CrudOperation;
import com.flowingcode.vaadin.addons.easycrud.CrudService;
import com.flowingcode.vaadin.addons.easycrud.EasyCrud;
import com.flowingcode.vaadin.addons.easycrud.EasyCrudI18n;
import com.flowingcode.vaadin.addons.easycrud.Person;
import com.flowingcode.vaadin.addons.easycrud.PersonFilter;
import com.flowingcode.vaadin.addons.easygrid.actions.EasyRowAction;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.VaadinSession;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class EasyCrudTest {

  // UI.setCurrent keeps only a weak reference, so the test holds the strong one
  private UI ui;

  @Before
  public void setUp() {
    // Easy Grid reads the locale of the current UI when it creates its columns
    ui = new UI();
    ui.setLocale(Locale.ENGLISH);
    UI.setCurrent(ui);
  }

  @After
  public void tearDown() {
    UI.setCurrent(null);
  }

  /** Records the filter of the last query and answers every query with no results. */
  @SuppressWarnings("serial")
  private static class RecordingService implements CrudService<Person, PersonFilter> {

    PersonFilter lastFilter;

    List<QuerySortOrder> lastSortOrders;

    int finds;

    final List<Person> saved = new ArrayList<>();

    final List<Person> deleted = new ArrayList<>();

    /** When set, every method throws it. */
    RuntimeException failure;

    private void failIfAsked() {
      if (failure != null) {
        throw failure;
      }
    }

    @Override
    public List<Person> find(PersonFilter filter, int offset, int limit,
        List<QuerySortOrder> sortOrders) {
      failIfAsked();
      lastFilter = filter;
      lastSortOrders = sortOrders;
      finds++;
      return List.of();
    }

    @Override
    public int count(PersonFilter filter) {
      failIfAsked();
      lastFilter = filter;
      return 0;
    }

    @Override
    public Person save(Person entity) {
      failIfAsked();
      saved.add(entity);
      return entity;
    }

    @Override
    public void delete(Person entity) {
      failIfAsked();
      deleted.add(entity);
    }
  }

  /** Records every call to the error handler. */
  @SuppressWarnings("serial")
  private static class RecordingErrorHandler implements CrudErrorHandler<Person> {

    final List<CrudOperation> operations = new ArrayList<>();

    final List<Person> beans = new ArrayList<>();

    @Override
    public void onError(CrudOperation operation, Person bean, Exception exception) {
      operations.add(operation);
      beans.add(bean);
    }
  }

  @SuppressWarnings("unchecked")
  private static void setValue(EasyCrud<Person, PersonFilter> crud, String property,
      Object value) {
    ((HasValue<?, Object>) crud.getFilterForm().field(property)).setValue(value);
  }

  @SuppressWarnings("unchecked")
  private static void setEntityValue(EasyCrud<Person, PersonFilter> crud, String property,
      Object value) {
    ((HasValue<?, Object>) crud.getEntityForm().field(property)).setValue(value);
  }

  /** Returns the entity dialog if it is open. */
  private static Optional<Dialog> openDialog(EasyCrud<Person, PersonFilter> crud) {
    return crud.getEntityForm().getParent()
        .filter(Dialog.class::isInstance)
        .map(Dialog.class::cast)
        .filter(Dialog::isOpened);
  }

  /** Clicks a row action on the given item, as the grid does. */
  private static void click(EasyRowAction<Person> action, Person item) throws Exception {
    // Easy Grid only runs actions from its renderer, through a package-private method
    Method execute = EasyRowAction.class.getDeclaredMethod("execute", Object.class);
    execute.setAccessible(true);
    execute.invoke(action, item);
  }

  /** Returns the confirmation dialog opened by a row action. */
  private ConfirmDialog openConfirmDialog() {
    // a confirm dialog attaches itself to the UI just before the response is sent
    ui.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    return ui.getChildren()
        .filter(ConfirmDialog.class::isInstance)
        .map(ConfirmDialog.class::cast)
        .filter(ConfirmDialog::isOpened)
        .findFirst()
        .orElseThrow();
  }

  private static void confirm(ConfirmDialog dialog) {
    ComponentUtil.fireEvent(dialog, new ConfirmDialog.ConfirmEvent(dialog, false));
  }

  private static PersonFilter queriedFilter(EasyCrud<Person, PersonFilter> crud,
      RecordingService service) {
    crud.getGrid().getLazyDataView().getItems().count();
    return service.lastFilter;
  }

  @Test
  public void testInitialFilterIsEmpty() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    PersonFilter filter = queriedFilter(crud, service);
    assertNull(filter.getFirstName());
    assertNull(filter.getAgeFrom());
  }

  @Test
  public void testSearchAppliesFilterForm() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    setValue(crud, "firstName", "Ana");
    setValue(crud, "ageFrom", 30);
    crud.search();

    PersonFilter filter = queriedFilter(crud, service);
    assertEquals("Ana", filter.getFirstName());
    assertEquals(Integer.valueOf(30), filter.getAgeFrom());
  }

  @Test
  public void testFilterIsNotAppliedUntilSearch() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    setValue(crud, "firstName", "Ana");

    assertNull(queriedFilter(crud, service).getFirstName());
  }

  @Test
  public void testClearResetsFilter() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    setValue(crud, "firstName", "Ana");
    crud.search();
    PersonFilter searched = queriedFilter(crud, service);

    crud.getFilterForm().getCancelButton().click();

    PersonFilter cleared = queriedFilter(crud, service);
    assertNull(cleared.getFirstName());
    assertNotSame(searched, cleared);
    assertTrue(crud.getFilterForm().field("firstName").isEmpty());
  }

  @Test
  public void testSearchButtonSearches() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    setValue(crud, "lastName", "Pérez");
    crud.getFilterForm().getSaveButton().click();

    assertEquals("Pérez", queriedFilter(crud, service).getLastName());
  }

  @Test
  public void testExposedComponentsAreTheOnesInUse() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    assertSame(PersonFilter.class, crud.getFilterForm().getBeanType());
    assertSame(Person.class, crud.getGrid().getBeanType());
    assertSame(Person.class, crud.getEntityForm().getBeanType());
    assertTrue(crud.getToolbar().getChildren().anyMatch(c -> c == crud.getCreateButton()));
  }

  @Test
  public void testCreateButtonOpensDialogOverNewBean() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    crud.getCreateButton().click();

    assertEquals("New", openDialog(crud).orElseThrow().getHeaderTitle());
    assertTrue(crud.getEntityForm().field("firstName").isEmpty());
  }

  @Test
  public void testSaveCreatesAndClosesDialog() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    crud.openCreateDialog();
    setEntityValue(crud, "firstName", "Ana");
    crud.getEntityForm().getSaveButton().click();

    assertEquals(1, service.saved.size());
    assertEquals("Ana", service.saved.get(0).getFirstName());
    assertFalse(openDialog(crud).isPresent());
  }

  @Test
  public void testEditDialogShowsBean() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);

    assertEquals("Edit", openDialog(crud).orElseThrow().getHeaderTitle());
    assertEquals("Ana", crud.getEntityForm().field("firstName").getValue());
  }

  @Test
  public void testSaveUpdatesBean() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    crud.getEntityForm().getSaveButton().click();

    assertEquals(List.of(person), service.saved);
    assertEquals("Anabel", person.getFirstName());
    assertFalse(openDialog(crud).isPresent());
  }

  @Test
  public void testCancelDiscardsChanges() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    crud.getEntityForm().getCancelButton().click();

    assertTrue(service.saved.isEmpty());
    assertEquals("Ana", person.getFirstName());
    assertFalse(openDialog(crud).isPresent());
  }

  @Test
  public void testClosingDialogFromOutsideCancels() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    crud.openCreateDialog();
    Dialog dialog = openDialog(crud).orElseThrow();
    dialog.close();

    assertFalse(openDialog(crud).isPresent());
    assertFalse(crud.getEntityForm().getParent().isPresent());
    assertTrue(service.saved.isEmpty());
  }

  @Test
  public void testOpeningAgainReplacesDialog() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    crud.openCreateDialog();
    Dialog first = openDialog(crud).orElseThrow();
    crud.openEditDialog(new Person(1L, "Ana", "García", null, 30, null, true));

    assertFalse(first.isOpened());
    assertEquals("Edit", openDialog(crud).orElseThrow().getHeaderTitle());
  }

  @Test
  public void testEditActionOpensEditDialog() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    click(crud.getEditAction(), person);

    assertEquals("Edit", openDialog(crud).orElseThrow().getHeaderTitle());
    assertEquals("Ana", crud.getEntityForm().field("firstName").getValue());
  }

  @Test
  public void testDeleteActionDeletesAfterConfirmation() throws Exception {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    click(crud.getDeleteAction(), person);
    assertTrue(service.deleted.isEmpty());

    confirm(openConfirmDialog());
    assertEquals(List.of(person), service.deleted);
  }

  @Test
  public void testSaveEventsCarryModeAndBean() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    List<CrudMode> modes = new ArrayList<>();
    List<Person> afterBeans = new ArrayList<>();
    crud.addBeforeSaveListener(e -> modes.add(e.getMode()));
    crud.addAfterSaveListener(e -> {
      modes.add(e.getMode());
      afterBeans.add(e.getBean());
    });
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openCreateDialog();
    setEntityValue(crud, "firstName", "Zoe");
    crud.save();
    crud.openEditDialog(person);
    crud.save();

    assertEquals(List.of(CrudMode.CREATE, CrudMode.CREATE, CrudMode.EDIT, CrudMode.EDIT), modes);
    assertEquals("Zoe", afterBeans.get(0).getFirstName());
    assertSame(person, afterBeans.get(1));
  }

  @Test
  public void testCancelledSaveKeepsDialogOpen() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.addBeforeSaveListener(e -> e.cancel());
    List<Person> after = new ArrayList<>();
    crud.addAfterSaveListener(e -> after.add(e.getBean()));

    crud.openCreateDialog();
    crud.getEntityForm().getSaveButton().click();

    assertTrue(service.saved.isEmpty());
    assertTrue(after.isEmpty());
    assertTrue(openDialog(crud).isPresent());
  }

  @Test
  public void testSaveDoesNothingWithoutDialog() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    crud.save();

    assertTrue(service.saved.isEmpty());
  }

  @Test
  public void testSaveErrorReachesHandlerAndKeepsDialogOpen() {
    RecordingService service = new RecordingService();
    RecordingErrorHandler handler = new RecordingErrorHandler();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(handler);
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    service.failure = new IllegalStateException("database down");
    crud.save();

    assertEquals(List.of(CrudOperation.SAVE), handler.operations);
    assertSame(person, handler.beans.get(0));
    assertTrue(openDialog(crud).isPresent());
  }

  @Test
  public void testDeleteEvents() throws Exception {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    List<String> calls = new ArrayList<>();
    crud.addBeforeDeleteListener(e -> calls.add("before " + e.getBean().getFirstName()));
    crud.addAfterDeleteListener(e -> calls.add("after " + e.getBean().getFirstName()));

    click(crud.getDeleteAction(), new Person(1L, "Ana", "García", null, 30, null, true));
    confirm(openConfirmDialog());

    assertEquals(List.of("before Ana", "after Ana"), calls);
  }

  @Test
  public void testCancelledDeleteDoesNotDelete() throws Exception {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.addBeforeDeleteListener(e -> e.cancel());

    click(crud.getDeleteAction(), new Person(1L, "Ana", "García", null, 30, null, true));
    confirm(openConfirmDialog());

    assertTrue(service.deleted.isEmpty());
  }

  @Test
  public void testDeleteErrorReachesHandler() throws Exception {
    RecordingService service = new RecordingService();
    RecordingErrorHandler handler = new RecordingErrorHandler();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(handler);
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);
    service.failure = new IllegalStateException("database down");

    click(crud.getDeleteAction(), person);
    confirm(openConfirmDialog());

    assertEquals(List.of(CrudOperation.DELETE), handler.operations);
    assertSame(person, handler.beans.get(0));
  }

  @Test
  public void testFetchErrorsReachHandler() {
    RecordingService service = new RecordingService();
    RecordingErrorHandler handler = new RecordingErrorHandler();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(handler);
    service.failure = new IllegalStateException("database down");

    assertEquals(0, crud.getGrid().getLazyDataView().getItems().count());
    assertEquals(List.of(CrudOperation.COUNT, CrudOperation.FIND), handler.operations);
    assertTrue(handler.beans.stream().allMatch(bean -> bean == null));
  }

  @Test
  public void testDeleteConfirmationCanBeReplaced() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setDeleteConfirmation("Bye", p -> "Delete " + p.getFirstName() + "?");

    click(crud.getDeleteAction(), new Person(1L, "Ana", "García", null, 30, null, true));

    ConfirmDialog dialog = openConfirmDialog();
    assertEquals("Bye", dialog.getElement().getProperty("header"));
    assertEquals("Delete Ana?", dialog.getElement().getProperty("message"));
    assertEquals("Delete", dialog.getElement().getProperty("confirmText"));
  }

  @Test
  public void testI18nRelabelsButtonsAndDialogs() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.openEditDialog(new Person());

    crud.setI18n(new EasyCrudI18n().setSearch("Find").setClear("Reset").setCreate("Add")
        .setCreateDialogTitle("New person").setEditDialogTitle("Edit person"));

    assertEquals("Find", crud.getFilterForm().getSaveButton().getText());
    assertEquals("Reset", crud.getFilterForm().getCancelButton().getText());
    assertEquals("Add", crud.getCreateButton().getText());
    assertEquals("Edit person", openDialog(crud).orElseThrow().getHeaderTitle());
    crud.openCreateDialog();
    assertEquals("New person", openDialog(crud).orElseThrow().getHeaderTitle());
  }

  /** Calls a package-private method of a row action, as its renderers do. */
  private static Object invoke(EasyRowAction<Person> action, String name, Object... args)
      throws Exception {
    Method method = args.length == 0
        ? EasyRowAction.class.getDeclaredMethod(name)
        : EasyRowAction.class.getDeclaredMethod(name, Object.class);
    method.setAccessible(true);
    return method.invoke(action, args);
  }

  @Test
  public void testRowActionsAreIconOnlyWithI18nLabels() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    Person person = new Person();
    assertEquals("Edit", invoke(crud.getEditAction(), "getLabel", person));
    assertEquals("Delete", invoke(crud.getDeleteAction(), "getLabel", person));

    crud.setI18n(new EasyCrudI18n().setEdit("Editar").setDelete("Eliminar"));

    assertEquals("Editar", invoke(crud.getEditAction(), "getLabel", person));
    assertEquals("Eliminar", invoke(crud.getDeleteAction(), "getLabel", person));
    // the "icon" theme is what Easy Grid gives a button that shows only its icon
    assertTrue(List.of(((String) invoke(crud.getEditAction(), "getTheme")).split(" "))
        .contains("icon"));
    assertTrue(List.of(((String) invoke(crud.getDeleteAction(), "getTheme")).split(" "))
        .contains("icon"));
  }

  @Test
  public void testI18nChangesDefaultConfirmation() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationTitle("Delete")
        .setDeleteConfirmationMessage("Sure?")
        .setDeleteConfirmationConfirm("Yes, delete")
        .setDeleteConfirmationCancel("Keep it"));

    click(crud.getDeleteAction(), new Person());

    ConfirmDialog dialog = openConfirmDialog();
    assertEquals("Delete", dialog.getElement().getProperty("header"));
    assertEquals("Sure?", dialog.getElement().getProperty("message"));
    assertEquals("Yes, delete", dialog.getElement().getProperty("confirmText"));
    assertEquals("Keep it", dialog.getElement().getProperty("cancelText"));
  }

  @Test
  public void testI18nKeepsConfirmationSetBefore() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setDeleteConfirmation("Bye", p -> "Gone for good?");
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationMessage("Sure?")
        .setDeleteConfirmationConfirm("Yes, delete"));

    click(crud.getDeleteAction(), new Person());

    ConfirmDialog dialog = openConfirmDialog();
    assertEquals("Gone for good?", dialog.getElement().getProperty("message"));
    assertEquals("Yes, delete", dialog.getElement().getProperty("confirmText"));
  }

  @Test
  public void testI18nKeepsConfirmationSetAfter() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationMessage("Sure?"));
    crud.setDeleteConfirmation("Bye", p -> "Gone for good?");
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationMessage("Really?"));

    click(crud.getDeleteAction(), new Person());

    assertEquals("Gone for good?", openConfirmDialog().getElement().getProperty("message"));
  }

  @Test
  public void testI18nReplacesConfirmationSetOnAction() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.getDeleteAction().withConfirmation("Bye", "Gone for good?");
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationMessage("Sure?"));

    click(crud.getDeleteAction(), new Person());

    assertEquals("Sure?", openConfirmDialog().getElement().getProperty("message"));
  }

  @Test
  @SuppressWarnings("unchecked")
  public void testBooleanFilterIsThreeStateSelect() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    Select<Boolean> select = (Select<Boolean>) crud.getFilterForm().field("active");

    assertNull(select.getValue());
    assertTrue(select.isEmptySelectionAllowed());
    assertEquals("Any", select.getEmptySelectionCaption());
    assertEquals("Yes", select.getItemLabelGenerator().apply(true));
    assertEquals("No", select.getItemLabelGenerator().apply(false));
    assertNull(queriedFilter(crud, service).getActive());

    select.setValue(false);
    crud.search();
    assertEquals(Boolean.FALSE, queriedFilter(crud, service).getActive());

    crud.setI18n(new EasyCrudI18n().setAny("Todos").setYes("Sí").setNo("No."));
    assertEquals("Todos", select.getEmptySelectionCaption());
    assertEquals("Sí", select.getItemLabelGenerator().apply(true));
    assertEquals("No.", select.getItemLabelGenerator().apply(false));
  }

  @Test
  public void testEntityFormKeepsCheckboxForBoolean() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    assertTrue(crud.getEntityForm().field("active") instanceof Checkbox);
  }

  @Test
  public void testBooleanFilterComponentCanBeReplaced() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    crud.getFilterForm().setComponentFactory(Boolean.class, RadioButtonGroup<Boolean>::new);

    assertTrue(crud.getFilterForm().field("active") instanceof RadioButtonGroup);
  }

  /** Returns the component the CRUD lays its parts out in. */
  private static Component searchView(EasyCrud<?, ?> crud) {
    return crud.getChildren().findFirst().orElseThrow()
        .getChildren().reduce((a, b) -> {
          throw new AssertionError("more than one search view");
        }).orElseThrow();
  }

  /** Asserts the default layout: the toolbar at the end of the filter form's button bar. */
  private static void assertToolbarInFilterForm(EasyCrud<Person, PersonFilter> crud) {
    assertEquals(List.of(crud.getFilterForm(), crud.getGrid()),
        searchView(crud).getChildren().toList());
    Component buttonBar = crud.getFilterForm().getSaveButton().getParent().orElseThrow();
    assertSame(buttonBar, crud.getToolbar().getParent().orElseThrow());
    assertEquals("end", crud.getToolbar().getElement().getAttribute("slot"));
  }

  /** Asserts the default layout of a collapsible filter: the toolbar below the details. */
  private static void assertToolbarBelowFilterDetails(EasyCrud<Person, PersonFilter> crud) {
    List<Component> children = searchView(crud).getChildren().toList();
    assertEquals(2, children.size());
    assertSame(crud.getGrid(), children.get(1));
    assertEquals(List.of(crud.getFilterDetails(), crud.getToolbar()),
        children.get(0).getChildren().toList());
    assertNull(crud.getToolbar().getElement().getAttribute("slot"));
    assertEquals(List.of(crud.getFilterForm()), crud.getFilterDetails().getContent().toList());
  }

  @Test
  public void testDefaultSearchViewPutsToolbarInFilterForm() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    assertToolbarInFilterForm(crud);
    // the toolbar comes after the Search and Clear buttons
    assertEquals(List.of(crud.getFilterForm().getSaveButton(),
        crud.getFilterForm().getCancelButton(), crud.getToolbar()),
        crud.getToolbar().getParent().orElseThrow().getChildren().toList());
  }

  @Test
  public void testSearchViewFactoryTakesToolbarOutOfFilterForm() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    // attached, moving the toolbar out of the button bar detaches it, which clears its slot
    ui.getInternals().setSession(stubSession());
    ui.add(crud);

    crud.setSearchViewFactory((filterForm, grid, toolbar) -> new Div(filterForm, toolbar, grid));

    assertEquals(List.of(crud.getFilterForm(), crud.getToolbar(), crud.getGrid()),
        searchView(crud).getChildren().toList());
    assertNull(crud.getToolbar().getElement().getAttribute("slot"));
    assertEquals(List.of(crud.getFilterForm().getSaveButton(),
        crud.getFilterForm().getCancelButton()),
        crud.getFilterForm().getSaveButton().getParent().orElseThrow().getChildren().toList());
  }

  @Test
  public void testSearchViewFactoryReplacesLayout() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    crud.setSearchViewFactory((filterForm, grid, toolbar) -> new Div(grid, toolbar));

    Component view = searchView(crud);
    assertTrue(view instanceof Div);
    assertEquals(List.of(crud.getGrid(), crud.getToolbar()), view.getChildren().toList());
    assertFalse(crud.getFilterForm().getParent().isPresent());
  }

  @Test
  public void testFilterIsNotCollapsibleByDefault() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    assertFalse(crud.isFilterCollapsible());
    assertFalse(crud.getFilterDetails().getParent().isPresent());
    assertToolbarInFilterForm(crud);
  }

  @Test
  public void testCollapsibleFilterTakesThePlaceOfTheForm() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());

    crud.setFilterCollapsible(true);

    Details details = crud.getFilterDetails();
    assertTrue(crud.isFilterCollapsible());
    assertToolbarBelowFilterDetails(crud);
    assertTrue(details.isOpened());
    assertEquals("Filters", details.getSummaryText());
  }

  @Test
  public void testCollapsibleFilterWorksWithSearchViewFactory() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setFilterCollapsible(true);

    crud.setSearchViewFactory(
        (filterForm, grid, toolbar) -> new Div(grid, new Div(toolbar, filterForm)));

    Component inner = searchView(crud).getChildren().toList().get(1);
    assertEquals(List.of(crud.getToolbar(), crud.getFilterDetails()),
        inner.getChildren().toList());
    assertEquals(List.of(crud.getFilterForm()), crud.getFilterDetails().getContent().toList());
  }

  @Test
  public void testCollapsibleFilterWithoutFormInLayout() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setSearchViewFactory((filterForm, grid, toolbar) -> new Div(grid, toolbar));

    crud.setFilterCollapsible(true);

    assertFalse(crud.getFilterDetails().getParent().isPresent());
    assertFalse(crud.getFilterForm().getParent().isPresent());
  }

  @Test
  public void testCollapsibleFilterCanBeTurnedOffAndKeepsOpenedState() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setFilterCollapsible(true);
    crud.getFilterDetails().setOpened(false);

    crud.setFilterCollapsible(false);

    assertToolbarInFilterForm(crud);
    assertFalse(crud.getFilterDetails().getParent().isPresent());

    crud.setFilterCollapsible(true);

    assertToolbarBelowFilterDetails(crud);
    assertFalse(crud.getFilterDetails().isOpened());
  }

  @Test
  public void testI18nSetsFilterSummary() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setFilterCollapsible(true);

    crud.setI18n(new EasyCrudI18n().setFilters("Filtros"));

    assertEquals("Filtros", crud.getFilterDetails().getSummaryText());
  }

  @Test
  public void testDialogFactoryBuildsDialogAndCrudStillSaves() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    List<Dialog> dialogs = new ArrayList<>();
    crud.setDialogFactory((entityForm, mode) -> {
      Dialog dialog = new Dialog(new Div(entityForm));
      dialog.setHeaderTitle(mode == CrudMode.CREATE ? "Add person" : "Change person");
      dialogs.add(dialog);
      return dialog;
    });

    crud.openCreateDialog();
    assertEquals("Add person", dialogs.get(0).getHeaderTitle());
    assertTrue(dialogs.get(0).isOpened());
    setEntityValue(crud, "firstName", "Ana");
    crud.save();
    assertEquals(1, service.saved.size());
    assertFalse(dialogs.get(0).isOpened());

    crud.openEditDialog(new Person());
    assertEquals("Change person", dialogs.get(1).getHeaderTitle());
    assertSame(dialogs.get(1), crud.getEntityForm().getParent().orElseThrow().getParent()
        .orElseThrow());
  }

  @Test
  public void testI18nKeepsTitleOfCustomDialog() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setDialogFactory((entityForm, mode) -> {
      Dialog dialog = new Dialog(entityForm);
      dialog.setHeaderTitle("Mine");
      return dialog;
    });
    crud.openCreateDialog();

    crud.setI18n(new EasyCrudI18n().setCreateDialogTitle("Other"));

    assertEquals("Mine", openDialog(crud).orElseThrow().getHeaderTitle());
  }

  @Test(expected = NullPointerException.class)
  public void testDialogFactoryMustReturnDialog() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setDialogFactory((entityForm, mode) -> null);

    crud.openCreateDialog();
  }

  @Test
  public void testSortOrdersReachService() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    Grid<Person> grid = crud.getGrid().getWrappedGrid();

    grid.sort(GridSortOrder.desc(grid.getColumnByKey("lastName")).build());
    crud.getGrid().getLazyDataView().getItems().count();

    assertEquals(1, service.lastSortOrders.size());
    assertEquals("lastName", service.lastSortOrders.get(0).getSorted());
    assertEquals(SortDirection.DESCENDING, service.lastSortOrders.get(0).getDirection());
  }

  @Test
  public void testRefreshFetchesAgainWithSameFilter() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    setValue(crud, "firstName", "Ana");
    crud.search();
    setValue(crud, "firstName", "Juan");
    PersonFilter searched = queriedFilter(crud, service);
    int finds = service.finds;

    crud.refresh();

    assertSame(searched, queriedFilter(crud, service));
    assertEquals("Ana", service.lastFilter.getFirstName());
    assertTrue(service.finds > finds);
  }

  @Test
  public void testCancelledSaveRestoresEntity() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    List<String> seen = new ArrayList<>();
    crud.addBeforeSaveListener(e -> {
      seen.add(e.getBean().getFirstName());
      e.cancel();
    });
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    crud.save();

    assertEquals(List.of("Anabel"), seen);
    assertEquals("Ana", person.getFirstName());
    assertEquals("Anabel", crud.getEntityForm().field("firstName").getValue());
    assertTrue(openDialog(crud).isPresent());
  }

  @Test
  public void testFailedSaveRestoresEntity() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(new RecordingErrorHandler());
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    service.failure = new IllegalStateException("database down");
    crud.save();

    assertEquals("Ana", person.getFirstName());
    assertTrue(openDialog(crud).isPresent());
  }

  @Test
  public void testSaveAfterFailureSavesFormValues() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(new RecordingErrorHandler());
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);
    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    service.failure = new IllegalStateException("database down");
    crud.save();

    service.failure = null;
    crud.save();

    assertEquals(List.of(person), service.saved);
    assertEquals("Anabel", person.getFirstName());
  }

  @Test
  public void testServiceGetsCopyOfFilter() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    setValue(crud, "firstName", "Ana");
    crud.search();
    PersonFilter first = queriedFilter(crud, service);

    setValue(crud, "firstName", "Juan");
    crud.search();
    PersonFilter second = queriedFilter(crud, service);

    assertNotSame(first, second);
    assertEquals("Ana", first.getFirstName());
    assertEquals("Juan", second.getFirstName());
  }

  @Test
  public void testReusedDialogDoesNotAccumulateListeners() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    Dialog cached = new Dialog();
    crud.setDialogFactory((entityForm, mode) -> {
      cached.add(entityForm);
      return cached;
    });
    int listeners = ComponentUtil.getListeners(cached, Dialog.OpenedChangeEvent.class).size();

    for (int i = 0; i < 3; i++) {
      crud.openCreateDialog();
      crud.closeDialog();
    }

    assertEquals(listeners,
        ComponentUtil.getListeners(cached, Dialog.OpenedChangeEvent.class).size());
  }

  @Test
  public void testNullConfirmationButtonsFallBackToDefaults() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setI18n(new EasyCrudI18n().setDeleteConfirmationConfirm(null)
        .setDeleteConfirmationCancel(null));

    click(crud.getDeleteAction(), new Person());

    ConfirmDialog dialog = openConfirmDialog();
    assertEquals("Delete", dialog.getElement().getProperty("confirmText"));
    assertEquals("Cancel", dialog.getElement().getProperty("cancelText"));
  }

  /**
   * Returns a session without a service that is always locked and in production mode, which is
   * enough for a component to attach and run JavaScript.
   */
  @SuppressWarnings("serial")
  private static VaadinSession stubSession() {
    DeploymentConfiguration configuration = (DeploymentConfiguration) Proxy.newProxyInstance(
        DeploymentConfiguration.class.getClassLoader(),
        new Class<?>[] {DeploymentConfiguration.class},
        (proxy, method, args) -> {
          if (method.getName().equals("isProductionMode")) {
            return true;
          }
          if (method.isDefault()) {
            return InvocationHandler.invokeDefault(proxy, method, args);
          }
          Class<?> type = method.getReturnType();
          return type == boolean.class ? false
              : type == int.class ? 0
              : type == long.class ? 0L
              : null;
        });
    return new VaadinSession(null) {
      @Override
      public boolean hasLock() {
        return true;
      }

      @Override
      public void checkHasLock() {
      }

      @Override
      public void checkHasLock(String message) {
      }

      @Override
      public DeploymentConfiguration getConfiguration() {
        return configuration;
      }
    };
  }

  @Test
  public void testDefaultErrorHandlerShowsI18nMessage() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setI18n(new EasyCrudI18n().setErrorMessage("No se pudo completar"));

    crud.openCreateDialog();
    service.failure = new IllegalStateException("database down");
    crud.save();

    // a notification attaches itself just before the response, which needs a session; it goes
    // into the open modal dialog on Vaadin 24 and into the UI on Vaadin 25
    ui.getInternals().setSession(stubSession());
    ui.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    assertTrue(descendants(ui)
        .filter(Notification.class::isInstance)
        .map(Notification.class::cast)
        .anyMatch(n -> "No se pudo completar".equals(n.getElement().getProperty("text"))));
  }

  private static Stream<Component> descendants(Component component) {
    return Stream.concat(Stream.of(component),
        component.getChildren().flatMap(EasyCrudTest::descendants));
  }

  @Test
  public void testCancelledSaveRestoresEntityWhenListenerClosesDialog() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.addBeforeSaveListener(e -> {
      crud.closeDialog();
      e.cancel();
    });
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    crud.save();

    assertEquals("Ana", person.getFirstName());
    assertFalse(openDialog(crud).isPresent());
  }

  @Test
  public void testFailedSaveRestoresEntityWhenListenerClosesDialog() {
    RecordingService service = new RecordingService();
    RecordingErrorHandler handler = new RecordingErrorHandler();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    crud.setErrorHandler(handler);
    crud.addBeforeSaveListener(e -> crud.closeDialog());
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    service.failure = new IllegalStateException("database down");
    crud.save();

    assertEquals(List.of(CrudOperation.SAVE), handler.operations);
    assertEquals("Ana", person.getFirstName());
  }

  @Test
  public void testCancelledSaveRestoresEntityWhenListenerOpensAnotherDialog() {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    Person other = new Person(2L, "Zoe", "Zeta", null, 99, null, false);
    crud.addBeforeSaveListener(e -> {
      crud.openEditDialog(other);
      e.cancel();
    });
    Person person = new Person(1L, "Ana", "García", null, 30, null, true);

    crud.openEditDialog(person);
    setEntityValue(crud, "firstName", "Anabel");
    crud.save();

    assertEquals("Ana", person.getFirstName());
    assertEquals(Long.valueOf(1L), person.getId());
    assertEquals(Integer.valueOf(30), person.getAge());
    assertEquals("Zoe", other.getFirstName());
  }

  @Test
  public void testFormDoesNotWriteIntoFiltersTheServiceGot() {
    RecordingService service = new RecordingService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);
    PersonFilter initial = queriedFilter(crud, service);

    setValue(crud, "firstName", "Ana");
    crud.search();
    assertNull(initial.getFirstName());

    crud.getFilterForm().getCancelButton().click();
    PersonFilter cleared = queriedFilter(crud, service);
    setValue(crud, "firstName", "Juan");
    crud.search();
    assertNull(cleared.getFirstName());
    assertEquals("Juan", queriedFilter(crud, service).getFirstName());
  }

  @Test
  public void testFailingDialogFactoryLeavesNoDialogState() throws Exception {
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new RecordingService());
    crud.setDialogFactory((entityForm, mode) -> null);

    try {
      crud.openEditDialog(new Person(1L, "Ana", "García", null, 30, null, true));
      fail("The dialog factory returned null");
    } catch (NullPointerException expected) {
      // the factory failed
    }

    // the state is private, and nothing public reads it while no dialog is open
    for (String name : List.of("dialog", "mode", "entitySnapshot")) {
      java.lang.reflect.Field field = EasyCrud.class.getDeclaredField(name);
      field.setAccessible(true);
      assertNull(name, field.get(crud));
    }
  }
}
