module gameplan {
    requires javafx.controls;
    requires com.calendarfx.view;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome;

    // JavaFX creates MainWindow (the Application class) reflectively
    exports com.gameplan;
}
