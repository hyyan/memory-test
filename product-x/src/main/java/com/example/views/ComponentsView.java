package com.example.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import java.util.ArrayList;
import java.util.List;

/**
 * Test page at "/": creates 5,000 components (2,500 text fields + 2,500 buttons). Another count
 * can be given with "/?n=1000".
 *  - #bump      : one small server round trip (click -> button text changes)
 *  - #updateAll : server changes the value of every text field
 */
@Route("")
public class ComponentsView extends Div implements BeforeEnterObserver {

  private final List<TextField> fields = new ArrayList<>();
  private int clicks = 0;
  private int version = 0;

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    int n = event.getLocation().getQueryParameters().getSingleParameter("n")
        .map(Integer::parseInt).orElse(5000);
    getStyle().set("padding", "1em");

    Button bump = new Button("Clicks: 0");
    bump.setId("bump");
    bump.addClickListener(e -> bump.setText("Clicks: " + (++clicks)));

    Button updateAll = new Button("Update all");
    updateAll.setId("updateAll");
    updateAll.addClickListener(e -> {
      version++;
      for (int i = 0; i < fields.size(); i++) {
        fields.get(i).setValue("v" + version + "-" + i);
      }
    });

    Div grid = new Div();
    grid.getStyle().set("display", "flex");
    grid.getStyle().set("flex-wrap", "wrap");
    grid.getStyle().set("gap", "4px");

    int pairs = n / 2;
    for (int i = 0; i < pairs; i++) {
      TextField field = new TextField();
      field.setValue("Item " + i);
      Button button = new Button("Button " + i);
      if (i == pairs - 1) {
        field.setId("last");
        button.setId("lastButton");
      }
      fields.add(field);
      grid.add(field, button);
    }

    H2 title = new H2("Components: " + n);
    title.setId("ready");
    add(title, bump, updateAll, grid);
  }
}
