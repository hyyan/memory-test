package com.example.views;

import com.webforj.component.Composite;
import com.webforj.component.button.Button;
import com.webforj.component.field.TextField;
import com.webforj.component.html.elements.Div;
import com.webforj.component.html.elements.H2;
import com.webforj.router.annotation.Route;
import com.webforj.router.event.DidEnterEvent;
import com.webforj.router.history.ParametersBag;
import com.webforj.router.observer.DidEnterObserver;
import java.util.ArrayList;
import java.util.List;

/**
 * Test page at "/": creates 5,000 components (2,500 text fields + 2,500 buttons). Another count
 * can be given with "/?n=1000".
 *  - #bump      : one small server round trip (click -> button text changes)
 *  - #updateAll : server changes the value of every text field
 */
@Route("/")
public class ComponentsView extends Composite<Div> implements DidEnterObserver {

  private final List<TextField> fields = new ArrayList<>();
  private int clicks = 0;
  private int version = 0;

  @Override
  public void onDidEnter(DidEnterEvent event, ParametersBag parameters) {
    int n = event.getLocation().getQueryParameters().getInt("n").orElse(5000);
    Div self = getBoundComponent();
    self.setStyle("padding", "1em");

    Button bump = new Button("Clicks: 0");
    bump.setAttribute("id", "bump");
    bump.onClick(e -> bump.setText("Clicks: " + (++clicks)));

    Button updateAll = new Button("Update all");
    updateAll.setAttribute("id", "updateAll");
    updateAll.onClick(e -> {
      version++;
      for (int i = 0; i < fields.size(); i++) {
        fields.get(i).setValue("v" + version + "-" + i);
      }
    });

    Div grid = new Div();
    grid.setStyle("display", "flex");
    grid.setStyle("flex-wrap", "wrap");
    grid.setStyle("gap", "4px");

    int pairs = n / 2;
    for (int i = 0; i < pairs; i++) {
      TextField field = new TextField();
      field.setValue("Item " + i);
      Button button = new Button("Button " + i);
      if (i == pairs - 1) {
        field.setAttribute("id", "last");
        button.setAttribute("id", "lastButton");
      }
      fields.add(field);
      grid.add(field, button);
    }

    H2 title = new H2("Components: " + n);
    title.setAttribute("id", "ready");
    self.add(title, bump, updateAll, grid);
  }
}
