package ui;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import coordination.Resolver;
import game.Difficulty;
import game.Puzzle;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import network.Discovery;
import network.PeerManager;
import network.PeerServer;
import protocol.Message;

public class SudokuApp extends Application {

	private Stage stage;
	private Scene scene;

	private final String ownPeerId = UUID.randomUUID().toString().substring(0, 8);
	private PeerServer server;
	private PeerManager peerManager;
	private Discovery discovery;
	private Resolver resolver;
	private SudokuController activeController;
	private final Set<String> activePlayers = new LinkedHashSet<>();
	private final ObservableList<String> pendingJoinRequests = FXCollections.observableArrayList();

	@Override
	public void start(Stage primaryStage) {
		stage = primaryStage;
		stage.setTitle("Mutex");

		scene = new Scene(new BorderPane());
		stage.setScene(scene);

		zeigeMenue();
		stage.show();
	}

	private void zeigeMenue() {
		cleanupNetwork();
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

		Label status = new Label("ID: " + ownPeerId);

		Button soloStart = new Button("Solo starten");
		soloStart.setPrefWidth(220);
		soloStart.setOnAction(e -> {
			Difficulty diff = (Difficulty) gruppe.getSelectedToggle().getUserData();
			long seed = new Random().nextLong();
			starteSpiel(Puzzle.generatePuzzle(diff, seed), false, false);
		});

		Button hostStart = new Button("Multiplayer hosten");
		hostStart.setPrefWidth(220);
		hostStart.setOnAction(e -> {
			Difficulty diff = (Difficulty) gruppe.getSelectedToggle().getUserData();
			starteHost(diff, status);
		});

		ComboBox<Discovery.GameInfo> gamesBox = new ComboBox<>();
		gamesBox.setPrefWidth(220);
		gamesBox.setPromptText("Kein Spiel gewählt");

		StringConverter<Discovery.GameInfo> converter = new StringConverter<>() {
			@Override
			public String toString(Discovery.GameInfo info) {
				return info == null ? "" : info.peerId() + " (" + info.address() + ":" + info.port() + ")";
			}

			@Override
			public Discovery.GameInfo fromString(String string) {
				return null;
			}
		};
		gamesBox.setConverter(converter);
		gamesBox.setButtonCell(new ListCell<>() {
			@Override
			protected void updateItem(Discovery.GameInfo item, boolean empty) {
				super.updateItem(item, empty);
				setText(empty || item == null ? gamesBox.getPromptText() : converter.toString(item));
			}
		});
		gamesBox.setCellFactory(lv -> new ListCell<>() {
			@Override
			protected void updateItem(Discovery.GameInfo item, boolean empty) {
				super.updateItem(item, empty);
				setText(empty || item == null ? null : converter.toString(item));
			}
		});

		Button suchen = new Button("Spiele suchen");
		suchen.setPrefWidth(105);
		suchen.setOnAction(e -> sucheSpiele(gamesBox, status));

		Button beitreten = new Button("Beitreten");
		beitreten.setPrefWidth(105);
		beitreten.setOnAction(e -> {
			Discovery.GameInfo selected = gamesBox.getValue();
			if (selected != null) {
				treteBei(selected, status);
			}
		});

		HBox joinRow = new HBox(10, suchen, beitreten);
		joinRow.setAlignment(Pos.CENTER);

		VBox menue = new VBox(14, titel, hinweis, schwierigkeiten, soloStart, hostStart, gamesBox, joinRow, status);
		menue.setAlignment(Pos.CENTER);
		menue.setPadding(new Insets(30));
		menue.setMinHeight(Region.USE_PREF_SIZE);
		menue.setPrefSize(520, 440);

		stage.setMinWidth(540);
		stage.setMinHeight(480);

		scene.setRoot(menue);
		stage.sizeToScene();
	}

	private void starteHost(Difficulty diff, Label status) {
		long seed = new Random().nextLong();
		Puzzle puzzle = Puzzle.generatePuzzle(diff, seed);

		PeerManager manager = new PeerManager();
		Discovery disc = new Discovery();
		PeerServer srv;
		try {
			srv = new PeerServer(0, manager);
			disc.startAnnouncing(ownPeerId, srv.getPort());
		} catch (IOException ex) {
			status.setText("Host-Fehler: " + ex.getMessage());
			return;
		}

		this.peerManager = manager;
		this.discovery = disc;
		this.server = srv;

		activePlayers.clear();
		activePlayers.add(ownPeerId);
		pendingJoinRequests.clear();
		this.resolver = new Resolver(activePlayers);

		final SudokuController[] controllerRef = new SudokuController[1];

		manager.setOnMessageReceived(msg -> {
			if (msg instanceof Message.JoinRequest req) {
				Platform.runLater(() -> {
					if (!activePlayers.contains(req.peerId()) && !pendingJoinRequests.contains(req.peerId())) {
						pendingJoinRequests.add(req.peerId());
					}
				});
				return;
			}
			if (msg instanceof Message.PlayerFinished || msg instanceof Message.PlayerLost) {
				resolver.handle(msg).ifPresent(gameOver -> {
					manager.broadcast(gameOver);
					if (controllerRef[0] != null) {
						controllerRef[0].handleIncomingMessage(gameOver);
					}
				});
			}
			manager.broadcast(msg);
			if (controllerRef[0] != null) {
				controllerRef[0].handleIncomingMessage(msg);
			}
		});

		srv.start();
		zeigeWarteraum(diff, seed, srv.getPort(), manager, puzzle, controllerRef);
	}

	private void zeigeWarteraum(
			Difficulty diff,
			long seed,
			int port,
			PeerManager manager,
			Puzzle puzzle,
			SudokuController[] controllerRef) {
		scene.setOnKeyPressed(null);

		Label titel = new Label("Warteraum");
		titel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");

		Label info = new Label("Host-ID: " + ownPeerId + " | Port: " + port + " | Schwierigkeit: " + anzeigeName(diff));
		Label anfrageLabel = new Label("Eingehende Beitrittsanfragen:");

		ListView<String> anfragenListe = new ListView<>(pendingJoinRequests);
		anfragenListe.setPrefHeight(160);
		anfragenListe.setPrefWidth(320);

		Label roomStatus = new Label("Warte auf Beitrittsanfragen.");

		Button annehmen = new Button("Annehmen & Spiel starten");
		annehmen.setPrefWidth(220);
		annehmen.setOnAction(e -> {
			String selectedPeerId = anfragenListe.getSelectionModel().getSelectedItem();
			if (selectedPeerId == null && !pendingJoinRequests.isEmpty()) {
				selectedPeerId = pendingJoinRequests.get(0);
			}
			if (selectedPeerId == null) {
				roomStatus.setText("Keine Anfrage ausgewählt.");
				return;
			}

			if (discovery != null) {
				discovery.stopAnnouncing();
				discovery = null;
			}

			pendingJoinRequests.remove(selectedPeerId);
			activePlayers.add(selectedPeerId);
			resolver = new Resolver(activePlayers);

			SudokuController controller = buildGameView(puzzle, true, true, msg -> {
				if (msg instanceof Message.PlayerFinished || msg instanceof Message.PlayerLost) {
					resolver.handle(msg).ifPresent(gameOver -> {
						manager.broadcast(gameOver);
						if (controllerRef[0] != null) {
							controllerRef[0].handleIncomingMessage(gameOver);
						}
					});
				}
				manager.broadcast(msg);
			});
			controllerRef[0] = controller;

			manager.sendTo(selectedPeerId, new Message.JoinAck(ownPeerId, seed, diff));
		});

		Button ablehnen = new Button("Ablehnen");
		ablehnen.setPrefWidth(105);
		ablehnen.setOnAction(e -> {
			String selectedPeerId = anfragenListe.getSelectionModel().getSelectedItem();
			if (selectedPeerId != null) {
				pendingJoinRequests.remove(selectedPeerId);
				manager.removeConnection(selectedPeerId);
				roomStatus.setText("Anfrage von " + selectedPeerId + " abgelehnt.");
			}
		});

		Button abbrechen = new Button("Abbrechen");
		abbrechen.setPrefWidth(105);
		abbrechen.setOnAction(e -> zeigeMenue());

		HBox actions = new HBox(10, ablehnen, abbrechen);
		actions.setAlignment(Pos.CENTER);

		VBox warteraum = new VBox(14, titel, info, anfrageLabel, anfragenListe, annehmen, actions, roomStatus);
		warteraum.setAlignment(Pos.CENTER);
		warteraum.setPadding(new Insets(30));
		warteraum.setPrefSize(520, 440);

		scene.setRoot(warteraum);
		stage.sizeToScene();
	}

	private void sucheSpiele(ComboBox<Discovery.GameInfo> gamesBox, Label status) {
		status.setText("Suche...");
		Thread.ofPlatform().daemon().start(() -> {
			Discovery disc = new Discovery();
			try {
				List<Discovery.GameInfo> found = disc.search(1500);
				Platform.runLater(() -> {
					gamesBox.getItems().setAll(found);
					if (!found.isEmpty()) {
						gamesBox.getSelectionModel().selectFirst();
					}
					status.setText("Gefunden: " + found.size());
				});
			} catch (IOException ex) {
				Platform.runLater(() -> status.setText("Suche fehlgeschlagen: " + ex.getMessage()));
			}
		});
	}

	private void treteBei(Discovery.GameInfo target, Label status) {
		status.setText("Warte auf Annahme durch Host...");
		Thread.ofPlatform().daemon().start(() -> {
			PeerManager manager = new PeerManager();
			manager.setOnMessageReceived(msg -> {
				if (msg instanceof Message.JoinAck ack) {
					Puzzle p = Puzzle.generatePuzzle(ack.difficulty(), ack.seed());
					Platform.runLater(() -> {
						this.peerManager = manager;
						buildGameView(p, true, false, manager::broadcast);
					});
					return;
				}
				if (activeController != null) {
					activeController.handleIncomingMessage(msg);
				}
			});
			try {
				manager.connectTo(target.address(), target.port(), ownPeerId);
			} catch (IOException ex) {
				Platform.runLater(() -> status.setText("Verbindung fehlgeschlagen: " + ex.getMessage()));
			}
		});
	}

	private void starteSpiel(Puzzle puzzle, boolean multiplayer, boolean isHost) {
		buildGameView(puzzle, multiplayer, isHost, null);
	}

	private SudokuController buildGameView(
			Puzzle puzzle,
			boolean multiplayer,
			boolean isHost,
			java.util.function.Consumer<Message> sender) {
		SudokuController controller = new SudokuController();
		this.activeController = controller;
		controller.configureMultiplayer(multiplayer, isHost, ownPeerId, sender);

		BorderPane rahmen = new BorderPane();
		rahmen.setCenter(controller.createGame(puzzle));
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
		return controller;
	}

	private void cleanupNetwork() {
		if (discovery != null) {
			discovery.stopAnnouncing();
			discovery = null;
		}
		if (server != null) {
			server.close();
			server = null;
		}
		if (peerManager != null) {
			for (String peerId : peerManager.getConnectedPeerIds()) {
				peerManager.removeConnection(peerId);
			}
			peerManager = null;
		}
		pendingJoinRequests.clear();
		activePlayers.clear();
		resolver = null;
		activeController = null;
	}

	private String anzeigeName(Difficulty schwierigkeit) {
		return switch (schwierigkeit) {
			case EASY -> "Leicht";
			case MEDIUM -> "Mittel";
			case HARD -> "Schwer";
		};
	}
}