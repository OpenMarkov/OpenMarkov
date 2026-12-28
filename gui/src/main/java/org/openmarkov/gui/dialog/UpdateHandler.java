package org.openmarkov.gui.dialog;

import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.gui.configuration.OperatingSystem;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.configuration.versionControl.Commit;
import org.openmarkov.gui.dialog.common.CommonOptions;
import org.openmarkov.gui.dialog.common.OptionDialog;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.HyperlinkEvent;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class UpdateHandler {
    
    private static final String JAR_URL = "https://openmarkov.github.io/OpenMarkov/OpenMarkov.jar";
    
    private static final String UPDATE_SCRIPT = """
            $appPid = @PID@
            $msi = @MSI@
            $log = @LOG@
            $exe = @EXE@
            
            Add-Type -AssemblyName System.Windows.Forms
            function Notify($text) {
                [void][System.Windows.Forms.MessageBox]::Show($text, 'OpenMarkov update')
            }
            
            # 1. Wait for the app to exit, so none of its files are locked or deleted under it
            Wait-Process -Id $appPid -Timeout 60 -ErrorAction SilentlyContinue
            
            # 2. Install (one UAC prompt). /passive shows the installer's progress bar and needs
            #    no input. 1223 = UAC declined, 1602 = user pressed Cancel in the installer
            $code = 1223
            try {
                $msiArgs = '/i "' + $msi + '" /passive /norestart /l*v "' + $log + '"'
                $p = Start-Process -FilePath 'msiexec.exe' -ArgumentList $msiArgs -Verb RunAs -Wait -PassThru
                $code = $p.ExitCode
            } catch {
                $code = 1223
            }
            
            # 3. Report and relaunch
            if ($code -eq 0 -or $code -eq 3010) {
                Remove-Item -LiteralPath $log -ErrorAction SilentlyContinue
                if ($code -eq 3010) {
                    Notify 'The update was installed, but Windows needs to restart to finish it.'
                } elseif ($exe -and (Test-Path -LiteralPath $exe)) {
                    Start-Process -FilePath $exe
                }
            } else {
                if ($code -eq 1223 -or $code -eq 1602) {
                    Remove-Item -LiteralPath $log -ErrorAction SilentlyContinue
                    Notify 'The update was cancelled.'
                } else {
                    Notify ("The update failed (error code $code).`nDetails: $log")
                }
                if ($exe -and (Test-Path -LiteralPath $exe)) {
                    Start-Process -FilePath $exe
                }
            }
            Remove-Item -LiteralPath $msi -ErrorAction SilentlyContinue
            Remove-Item -LiteralPath $PSCommandPath -ErrorAction SilentlyContinue
            """;
    
    public static void visualCheckUpdate() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(UpdateHandler::visualCheckUpdate);
            return;
        }
        
        var searchingDialog = createProgressDialog("Checking for updates", "Searching for updates...");
        
        var worker = new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                String updateCommitHash = requestToString(new URI("https://openmarkov.github.io/OpenMarkov/commit_hash.bin")).trim();
                
                Commit updateRegisteredCommit = Commit.ALL.get()
                                                          .stream()
                                                          .filter(commit -> commit.sha().equals(updateCommitHash))
                                                          .findFirst()
                                                          .orElse(null);
                int updateRegisteredCommitIndex = Commit.ALL.get().indexOf(updateRegisteredCommit);
                int currentCommitIndex = Commit.CURRENT.get() == null ? -1 : Commit.ALL.get()
                                                                                       .indexOf(Commit.CURRENT.get());
                
                return updateRegisteredCommitIndex < currentCommitIndex || currentCommitIndex == -1;
            }
            
            @Override
            protected void done() {
                searchingDialog.setVisible(false);
                searchingDialog.dispose();
                if (isCancelled()) {
                    return;
                }
                try {
                    if (get()) {
                        askAndUpdate(OperatingSystem.CURRENT_OS);
                    } else {
                        showMessageDialog("No new update", "<html>You are already on the latest version</html>");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof IOException) {
                        showMessageDialog("No connection",
                                          "<html>Couldn't find updates.<br><br>Perhaps you are not connected to Internet?</html>");
                    } else {
                        e.getCause().printStackTrace();
                        showMessageDialog("Update check failed", "<html>Couldn't check for updates.</html>");
                    }
                }
            }
        };
        cancelOnClose(searchingDialog, worker);
        ComponentUtilities.showDialog(searchingDialog);
        worker.execute();
    }
    
    /** On Windows, installs the update if the user accepts it; on any other system, says where to download it. */
    static void askAndUpdate(OperatingSystem system) {
        if (system != OperatingSystem.WINDOWS) {
            showWhereToDownloadTheUpdate();
        } else if (theUserAcceptsTheUpdate()) {
            downloadForWindows();
        }
    }
    
    private static void showWhereToDownloadTheUpdate() {
        var text = new JEditorPane("text/html", "<html>A new experimental update has been found.<br><br>"
                + "On this system OpenMarkov does not install it by itself. Download it from:<br><br>"
                + "<a href=\"" + JAR_URL + "\">" + JAR_URL + "</a><br><br>"
                + "It runs with Java 25: java -jar OpenMarkov.jar</html>");
        text.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        text.setEditable(false);
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        text.addHyperlinkListener(event -> {
            if (event.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                openInTheBrowser(event.getURL());
            }
        });
        var dialog = new JDialog(MainGUI.INSTANCE);
        dialog.setTitle("New update");
        dialog.getContentPane().add(text);
        dialog.pack();
        dialog.setModal(true);
        ComponentUtilities.showDialog(dialog);
    }
    
    /** Opens {@code url} in the browser of the system; does nothing if Java cannot open one. */
    private static void openInTheBrowser(URL url) {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            return;
        }
        try {
            Desktop.getDesktop().browse(url.toURI());
        } catch (IOException | URISyntaxException e) {
            throw new UnrecoverableException(e);
        }
    }
    
    /**
     * Asks whether to update now and, if so, whether to save each network with unsaved changes.
     *
     * @return whether the update goes on: the user said yes and cancelled none of the questions about saving
     */
    static boolean theUserAcceptsTheUpdate() {
        OptionDialog<CommonOptions.YesNo> yesNoOptionDialog = new OptionDialog<>(MainGUI.INSTANCE,
                                                                                 "New update",
                                                                                 "<html>A new experimental update has been found.<br><br>"
                                                                                         + "The application will close, install the update and restart. "
                                                                                         + "Do you want to update?</html>",
                                                                                 CommonOptions.YesNo.class);
        if (yesNoOptionDialog.request(CommonOptions.YesNo.NO) != CommonOptions.YesNo.YES) {
            return false;
        }
        try {
            return MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant()
                                             .getNetworkFileHandler()
                                             .askToSaveEveryNetwork();
        } catch (WriterException e) {
            throw new UnrecoverableException(e);
        }
    }
    
    private static void downloadForWindows() {
        var progressUi = createDownloadDialog();
        var downloadingDialog = progressUi.dialog();
        
        var worker = new SwingWorker<Path, long[]>() {
            @Override
            protected Path doInBackground() throws Exception {
                long[] lastPublish = {0};
                return downloadToTempFile("https://openmarkov.github.io/OpenMarkov/installers/windows/OpenMarkov.msi", "OpenMarkov", ".msi", (read, total) -> {
                    long now = System.nanoTime();
                    if (now - lastPublish[0] > 100_000_000L || read == total) {
                        lastPublish[0] = now;
                        publish(new long[]{read, total});
                    }
                });
            }
            
            @Override
            protected void process(List<long[]> chunks) {
                long[] latest = chunks.get(chunks.size() - 1);
                progressUi.update(latest[0], latest[1]);
            }
            
            @Override
            protected void done() {
                downloadingDialog.setVisible(false);
                downloadingDialog.dispose();
                if (isCancelled()) {
                    return;
                }
                try {
                    installOnWindows(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showMessageDialog("No connection",
                                      "<html>Couldn't download the new update.<br><br>Perhaps your connection to Internet was cut-off?</html>");
                }
            }
        };
        cancelOnClose(downloadingDialog, worker);
        ComponentUtilities.showDialog(downloadingDialog);
        worker.execute();
    }
    
    private static void installOnWindows(Path msi) {
        var preparingDialog = createProgressDialog("Updating", "Starting the installer...");
        preparingDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        
        var worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                String exe = ProcessHandle.current().info().command()
                                          .filter(cmd -> !Path.of(cmd)
                                                              .getFileName()
                                                              .toString()
                                                              .toLowerCase()
                                                              .startsWith("java"))
                                          .orElse("");
                startWindowsUpdater(msi, exe);
                return null;
            }
            
            @Override
            protected void done() {
                preparingDialog.setVisible(false);
                preparingDialog.dispose();
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    try {
                        Files.deleteIfExists(msi);
                    } catch (IOException ignored) {
                    }
                    showMessageDialog("Update failed", "<html>The update failed.<br><br>The installer could not be started.</html>");
                    return;
                }
                if (Commit.CURRENT_COMMIT_HASH.get() instanceof String currentCommitHash) {
                    UserPreferences.LAST_COMMIT.set(currentCommitHash);
                } else {
                    UserPreferences.LAST_COMMIT.clear();
                }
                System.exit(0);
            }
        };
        ComponentUtilities.showDialog(preparingDialog);
        worker.execute();
    }
    
    private static void startWindowsUpdater(Path msi, String exe) throws IOException {
        Path log = Files.createTempFile("openmarkov-update", ".log");
        Path script = Files.createTempFile("openmarkov-update", ".ps1");
        
        String content = UPDATE_SCRIPT
                .replace("@PID@", Long.toString(ProcessHandle.current().pid()))
                .replace("@MSI@", correctQuotes(msi.toAbsolutePath().toString()))
                .replace("@LOG@", correctQuotes(log.toAbsolutePath().toString()))
                .replace("@EXE@", correctQuotes(exe));
        
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        byte[] bytes = new byte[body.length + 3];
        bytes[0] = (byte) 0xEF;
        bytes[1] = (byte) 0xBB;
        bytes[2] = (byte) 0xBF;
        System.arraycopy(body, 0, bytes, 3, body.length);
        Files.write(script, bytes);
        
        new ProcessBuilder("powershell.exe",
                           "-NoProfile", "-NonInteractive",
                           "-WindowStyle", "Hidden",
                           "-ExecutionPolicy", "Bypass",
                           "-File", script.toAbsolutePath().toString())
                .redirectInput(ProcessBuilder.Redirect.from(new File("NUL")))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
    }
    
    private static String correctQuotes(String content) {
        return "'" + content.replace("'", "''") + "'";
    }
    
    private static JDialog createProgressDialog(String title, String text) {
        var dialog = new JDialog(MainGUI.INSTANCE);
        dialog.setTitle(title);
        dialog.getContentPane().add(new JLabel(text));
        dialog.pack();
        return dialog;
    }
    
    private record DownloadDialog(JDialog dialog, JLabel label, JProgressBar bar) {
        void update(long read, long total) {
            double readMb = read / 1048576.0;
            if (total > 0) {
                bar.setIndeterminate(false);
                bar.setValue((int) (read * 100 / total));
                label.setText(String.format("Downloading the new version... %.1f / %.1f MB", readMb, total / 1048576.0));
            } else {
                // Server did not report the size: keep the bar indeterminate
                label.setText(String.format("Downloading the new version... %.1f MB", readMb));
            }
        }
    }
    
    private static DownloadDialog createDownloadDialog() {
        var dialog = new JDialog(MainGUI.INSTANCE);
        dialog.setTitle("Updating");
        
        var label = new JLabel("Downloading the new version...");
        var bar = new JProgressBar(0, 100);
        bar.setIndeterminate(true);
        bar.setStringPainted(true);
        bar.setPreferredSize(new Dimension(380, 22));
        
        var panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        panel.add(label, BorderLayout.NORTH);
        panel.add(bar, BorderLayout.CENTER);
        
        dialog.getContentPane().add(panel);
        dialog.pack();
        return new DownloadDialog(dialog, label, bar);
    }
    
    private static void cancelOnClose(JDialog dialog, SwingWorker<?, ?> worker) {
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                worker.cancel(true);
            }
        });
    }
    
    private static void showMessageDialog(String title, String htmlText) {
        var dialog = new JDialog(MainGUI.INSTANCE);
        dialog.setTitle(title);
        dialog.getContentPane().add(new JLabel(htmlText));
        dialog.pack();
        dialog.setModal(true);
        ComponentUtilities.showDialog(dialog);
    }
    
    public static String requestToString(URI uri) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newBuilder()
                                           .connectTimeout(Duration.ofSeconds(10))
                                           .followRedirects(HttpClient.Redirect.NORMAL)
                                           .build()) {
            
            HttpRequest request = HttpRequest.newBuilder()
                                             .uri(uri)
                                             .timeout(Duration.ofSeconds(15))
                                             .GET()
                                             .build();
            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            if (response.statusCode() != 200) {
                throw new IOException("Unexpected HTTP status: " + response.statusCode());
            }
            return response.body();
        }
    }
    
    @FunctionalInterface
    public interface ProgressListener {
        void onProgress(long bytesRead, long totalBytes);
    }
    
    public static Path downloadToTempFile(String url, String prefix, String suffix, ProgressListener listener)
            throws IOException, InterruptedException {
        Path tempFile = Files.createTempFile(prefix, suffix);
        try (HttpClient client = HttpClient.newBuilder()
                                           .followRedirects(HttpClient.Redirect.NORMAL)
                                           .connectTimeout(Duration.ofSeconds(15))
                                           .build()) {
            
            HttpRequest request = HttpRequest.newBuilder()
                                             .uri(URI.create(url))
                                             .timeout(Duration.ofMinutes(2))
                                             .GET()
                                             .build();
            
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IOException("Download failed with HTTP status: " + response.statusCode());
                }
                long total = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                
                try (OutputStream out = Files.newOutputStream(tempFile)) {
                    byte[] buffer = new byte[64 * 1024];
                    long read = 0;
                    int n;
                    listener.onProgress(0, total);
                    while ((n = in.read(buffer)) != -1) {
                        if (Thread.currentThread().isInterrupted()) {
                            throw new InterruptedException("Download cancelled");
                        }
                        out.write(buffer, 0, n);
                        read += n;
                        listener.onProgress(read, total);
                    }
                }
            }
            return tempFile;
        } catch (IOException | InterruptedException e) {
            Files.deleteIfExists(tempFile);
            throw e;
        }
    }
    
}
