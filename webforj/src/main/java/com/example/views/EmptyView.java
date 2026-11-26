package com.example.views;

import com.webforj.component.Composite;
import com.webforj.component.html.elements.Div;
import com.webforj.component.html.elements.H2;
import com.webforj.router.annotation.Route;

/** Page at "/empty": a session with no components, used as the starting point of the measurement. */
@Route("/empty")
public class EmptyView extends Composite<Div> {

  public EmptyView() {
    H2 title = new H2("Empty page");
    title.setAttribute("id", "ready");
    getBoundComponent().add(title);
  }
}
