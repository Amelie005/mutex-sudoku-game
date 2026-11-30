package ui;

import game.Difficulty;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Starts the GUI of the sudoku game.
 * Shows the main menu first and switches to the game when the player starts one.
 */
public class SudokuApp extends Application {

	/** The main window of the application. */
	private Stage stage;

	/** The scene of the window. Its content is replaced when switching between menu and game. */
	private Scene scene;

	/**
	 * Opens the window and shows the main menu.
	 * @param primaryStage The window created by JavaFX
	 */
	@Override
	public void start(Stage primaryStage) {
		stage = primaryStage;
		stage.setTitle("Mutex");

		scene = new Scene(new BorderPane());
		stage.setScene(scene);

		zeigeMenue();
		stage.show();
	}

	/**
	 * Shows the main menu where the player chooses a difficulty and starts a game.
	 */
	private void zeigeMenue() {
		scene.setOnKeyPressed(null);

		Label titel = new Label("Mutex");
		titel.setStyle("-fx-font-size: 36px; -fx-font-weight: bold;");

		Label hinweis = new Label("Schwierigkeit wählen");
		hinweis.setStyle("-fx-font-size: 16px;");

		ToggleGroup gruppe = new ToggleGroup();
		HBox schwierigkeiten = new HBox(10);
		schwierigkeiten.setAlignment(Pos.CENTER);

		for (Difficulty schwierigkeit : Difficulty.values()) {
			ToggleButton knopf = new ToggleButton(anzeigeName(schwierigkeit));
			knopf.setUserData(schwierigkeit);
			knopf.setToggleGroup(gruppe);
			knopf.setPrefWidth(110);
			knopf.setStyle("-fx-font-size: 15px;");
			schwierigkeiten.getChildren().add(knopf);
		}
		gruppe.getToggles().get(0).setSelected(true);

		Button start = new Button("Spiel starten");
		start.setPrefWidth(200);
		start.setStyle("-fx-font-size: 16px;");
		start.setOnAction(e -> {
			if (gruppe.getSelectedToggle() == null) {
				return;
			}
			starteSpiel((Difficulty) gruppe.getSelectedToggle().getUserData());
		});

		VBox menue = new VBox(20, titel, hinweis, schwierigkeiten, start);
		menue.setAlignment(Pos.CENTER);
		menue.setPadding(new Insets(40));
		menue.setPrefSize(500, 400);

		scene.setRoot(menue);
		stage.sizeToScene();
	}

	/**
	 * Starts a new game with the given difficulty.
	 * A new controller is created for every game, so nothing from the last game is left over.
	 * @param schwierigkeit The difficulty chosen in the menu
	 */
	private void starteSpiel(Difficulty schwierigkeit) {
		SudokuController controller = new SudokuController();

		BorderPane rahmen = new BorderPane();
		rahmen.setCenter(controller.createGame(schwierigkeit));
		rahmen.setRight(controller.erstelleSeitenleiste());
		rahmen.setBottom(controller.getStatusleiste());
		BorderPane.setAlignment(controller.getStatusleiste(), Pos.CENTER);

		Button menueKnopf = new Button("Menü");
		menueKnopf.setOnAction(e -> zeigeMenue());
		BorderPane.setMargin(menueKnopf, new Insets(10));
		rahmen.setTop(menueKnopf);

		scene.setOnKeyPressed(e -> controller.verarbeiteTaste(e.getCode()));
		scene.setRoot(rahmen);
		stage.sizeToScene();
	}

	/**
	 * Returns the German name of a difficulty for the menu buttons.
	 * @param schwierigkeit The difficulty
	 * @return The name shown on the button
	 */
	private String anzeigeName(Difficulty schwierigkeit) {
		switch (schwierigkeit.name()) {
			case "EASY": return "Leicht";
			case "MEDIUM": return "Mittel";
			case "HARD": return "Schwer";
			default: return schwierigkeit.name();
		}
	}
}