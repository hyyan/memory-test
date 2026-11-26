package com.example.views;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.Route;

/** Page at "/empty": a session with no components, used as the starting point of the measurement. */
@Route("empty")
public class EmptyView extends Div {

  public EmptyView() {
    H2 title = new H2("Empty page");
    title.setId("ready");
    add(title);
  }
}
