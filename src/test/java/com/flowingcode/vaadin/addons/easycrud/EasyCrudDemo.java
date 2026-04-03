package com.flowingcode.vaadin.addons.easycrud;

import com.flowingcode.vaadin.addons.demo.DemoSource;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@PageTitle("Easy CRUD Add-on Demo")
@SuppressWarnings("serial")
@Route(value = "demo", layout = EasyCrudDemoView.class)
public class EasyCrudDemo extends Div {

  public EasyCrudDemo() {
    add(new EasyCrudAddon());
  }
}
