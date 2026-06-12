package com.walkman;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.List;

/** Main window: the Walkman deck plus tape management and the tape's song list. */
public class WalkmanFrame extends JFrame {

    private final CassetteStore store = new CassetteStore();
    private final TapePlayer player   = new TapePlayer();
    private final WalkmanBody body    = new WalkmanBody(player);

    private final DefaultComboBoxModel<String> tapeModel = new DefaultComboBoxModel<>();
    private final JComboBox<String> tapeBox = new JComboBox<>(tapeModel);
    private final DefaultListModel<String> songModel = new DefaultListModel<>();
    private final JList<String> songList = new JList<String>(songModel) {
        @Override public String getToolTipText(java.awt.event.MouseEvent e) {
            int i = locationToIndex(e.getPoint());
            if (i >= 0) {
                java.awt.Rectangle b = getCellBounds(i, i);
                if (b != null && b.contains(e.getPoint())) return getModel().getElementAt(i);
            }
            return null;
        }
    };

    private JComponent sidePanel;
    private JComponent topBar;
    private FlatButton toggleBtn;
    private boolean sideVisible = true;
    private int sideWidth = 240;

    private boolean syncing = false;

    public WalkmanFrame() {
        super("Walkman \u2014 Cassette Player");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        getContentPane().setBackground(new Color(0x15171B));
        getContentPane().setLayout(new BorderLayout());

        topBar = buildTopBar();
        add(topBar, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        sidePanel = buildSidePanel();
        add(sidePanel, BorderLayout.EAST);

        wireTransport();
        wirePlayerListener();
        installShortcuts();

        // seed a starter tape on first run
        if (store.getCassettes().isEmpty()) {
            store.createCassette("Mixtape 1");
        }
        refreshTapeList();
        loadSelectedCassette();

        startAnimationTimer();

        pack();
        // keep the window at least as wide as the control bar so its buttons
        // (including the show/hide toggle) never wrap onto a clipped second row
        int barW = topBar.getPreferredSize().width + getInsets().left + getInsets().right + 16;
        setMinimumSize(new Dimension(Math.max(440, barW), 660));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------ UI build

    private JComponent buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setBackground(new Color(0x1B1E23));
        bar.setBorder(new EmptyBorder(4, 10, 4, 10));

        JLabel title = new JLabel("TAPE");
        title.setForeground(new Color(0xBFC6CE));
        title.setFont(new Font("SansSerif", Font.BOLD, 12));
        bar.add(title);

        tapeBox.setPreferredSize(new Dimension(180, 28));
        tapeBox.addActionListener(e -> { if (!syncing) onTapeSelected(); });
        bar.add(tapeBox);

        bar.add(barButton("New Tape", e -> onNewTape()));
        bar.add(barButton("Add Songs\u2026", e -> onAddSongs()));
        bar.add(barButton("Delete", e -> onDeleteTape()));

        toggleBtn = barButton("Hide Songs", e -> toggleSidePanel());
        bar.add(toggleBtn);

        return bar;
    }

    private FlatButton barButton(String text, ActionListener a) {
        FlatButton b = new FlatButton(text);
        b.setFocusable(false);
        b.addActionListener(a);
        return b;
    }

    private JComponent buildSidePanel() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(new Color(0x1B1E23));
        side.setBorder(new EmptyBorder(10, 8, 10, 10));
        side.setPreferredSize(new Dimension(230, 100));

        JLabel header = new JLabel("TAPE CONTENTS");
        header.setForeground(new Color(0x9AA2AB));
        header.setFont(new Font("SansSerif", Font.BOLD, 11));
        header.setBorder(new EmptyBorder(0, 2, 8, 0));
        side.add(header, BorderLayout.NORTH);

        songList.setBackground(new Color(0x121418));
        songList.setForeground(new Color(0xD8DCE2));
        songList.setSelectionBackground(new Color(0x2E8B57));
        songList.setSelectionForeground(Color.WHITE);
        songList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        songList.setFixedCellHeight(24);
        songList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int i = songList.getSelectedIndex();
                    if (i >= 0) { body.setEjected(false); player.playIndex(i); }
                }
            }
        });
        JScrollPane sp = new JScrollPane(songList);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0x2A2E35)));
        sp.getViewport().setBackground(new Color(0x121418));
        ToolTipManager.sharedInstance().registerComponent(songList);
        side.add(sp, BorderLayout.CENTER);

        JLabel hint = new JLabel("<html>Double-click a song to play.<br>Only this tape's songs play.</html>");
        hint.setForeground(new Color(0x6C7079));
        hint.setFont(new Font("SansSerif", Font.PLAIN, 10));
        hint.setBorder(new EmptyBorder(8, 2, 0, 0));
        side.add(hint, BorderLayout.SOUTH);

        sideWidth = side.getPreferredSize().width;
        return side;
    }

    /** Collapse or reveal the TAPE CONTENTS panel, resizing the window to match. */
    private void toggleSidePanel() {
        sideVisible = !sideVisible;
        sidePanel.setVisible(sideVisible);
        toggleBtn.setText(sideVisible ? "Hide Songs" : "Show Songs");
        int delta = sideWidth + 4;
        Dimension d = getSize();
        int newW = d.width + (sideVisible ? delta : -delta);
        setSize(new Dimension(Math.max(440, newW), d.height));
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    // ------------------------------------------------------------ wiring

    private void wireTransport() {
        body.playKey.addActionListener(e -> { body.setEjected(false); player.togglePlayPause(); });
        body.stopKey.addActionListener(e -> player.stop());
        body.rewKey.addActionListener(e -> { body.setEjected(false); player.rewind(); });
        body.ffKey.addActionListener(e -> { body.setEjected(false); player.fastForward(); });
        body.ejectKey.addActionListener(e -> onEject());
    }

    private void wirePlayerListener() {
        player.setListener(new TapePlayer.Listener() {
            @Override public void onTrackChanged() {
                int i = player.getIndex();
                if (i >= 0 && i < songModel.size()) songList.setSelectedIndex(i);
                Cassette c = player.getCassette();
                if (c != null) { c.setCurrentIndex(i); store.save(); }
                updatePlayGlyph();
            }
            @Override public void onStateChanged() { updatePlayGlyph(); }
            @Override public void onEndOfTape()    { updatePlayGlyph(); }
        });
    }

    private void updatePlayGlyph() {
        body.playKey.setGlyph(player.isPlaying() ? DeckKey.Glyph.PAUSE : DeckKey.Glyph.PLAY);
    }

    private void installShortcuts() {
        JComponent root = (JComponent) getContentPane();
        bind(root, "SPACE", () -> player.togglePlayPause());
        bind(root, "S", () -> player.stop());
        bind(root, "LEFT", () -> player.rewind());
        bind(root, "RIGHT", () -> player.fastForward());
    }

    private void bind(JComponent c, String key, Runnable r) {
        Object id = "act-" + key;
        c.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), id);
        c.getActionMap().put(id, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
    }

    // --------------------------------------------------------- animation

    private void startAnimationTimer() {
        Timer t = new Timer(1000 / 30, e -> { body.tick(); body.repaint(); });
        t.start();
    }

    // ------------------------------------------------------ tape actions

    private void onTapeSelected() {
        int i = tapeBox.getSelectedIndex();
        List<Cassette> all = store.getCassettes();
        if (i >= 0 && i < all.size()) {
            store.setSelected(all.get(i));
            store.save();
            loadSelectedCassette();
        }
    }

    private void onNewTape() {
        String name = JOptionPane.showInputDialog(this, "Name this cassette:", "New Tape",
                JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;
        store.createCassette(name.trim().isEmpty() ? "New Tape" : name.trim());
        refreshTapeList();
        loadSelectedCassette();
    }

    private void onDeleteTape() {
        Cassette c = store.getSelected();
        if (c == null) return;
        int r = JOptionPane.showConfirmDialog(this,
                "Delete cassette \"" + c.getName() + "\"?\n(The audio files on your disk are not removed.)",
                "Delete Tape", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            player.stop();
            store.deleteCassette(c);
            if (store.getCassettes().isEmpty()) store.createCassette("Mixtape 1");
            refreshTapeList();
            loadSelectedCassette();
        }
    }

    private void onAddSongs() {
        Cassette c = store.getSelected();
        if (c == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(true);
        fc.setDialogTitle("Add songs to \"" + c.getName() + "\"");
        fc.setFileFilter(new FileNameExtensionFilter(
                "Audio (mp3, wav, aiff, au)", "mp3", "wav", "wave", "aif", "aiff", "au"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            for (File f : fc.getSelectedFiles()) c.addSong(f.getAbsolutePath());
            store.save();
            refreshSongList(c);
        }
    }

    private void onEject() {
        player.stop();
        body.setEjected(true);      // cassette disappears from the window
        songList.clearSelection();
        body.repaint();
        JOptionPane.showMessageDialog(this,
                "Tape ejected. Press \u25B6 or pick a tape to load it again.",
                "Eject", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------ helpers

    private void refreshTapeList() {
        syncing = true;
        tapeModel.removeAllElements();
        for (Cassette c : store.getCassettes()) tapeModel.addElement(c.getName());
        Cassette sel = store.getSelected();
        if (sel != null) tapeBox.setSelectedItem(sel.getName());
        syncing = false;
    }

    private void loadSelectedCassette() {
        Cassette c = store.getSelected();
        player.loadCassette(c);
        body.setEjected(false);
        body.setTapeName(c == null ? "NO TAPE" : c.getName());
        refreshSongList(c);
        updatePlayGlyph();
        body.repaint();
    }

    private void refreshSongList(Cassette c) {
        songModel.clear();
        if (c != null) {
            for (String p : c.getSongPaths()) songModel.addElement(Cassette.displayName(p));
            if (!c.isEmpty()) songList.setSelectedIndex(c.getCurrentIndex());
        }
    }

    // ------------------------------------------------------------ launch

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new WalkmanFrame().setVisible(true));
    }
}
