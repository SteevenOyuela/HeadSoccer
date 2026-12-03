package presentation;

import domain.Log;
import java.io.File;
import java.io.IOException;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Música de fondo y canciones de los personajes, en {@value #MUSIC_FOLDER} (archivos WAV). El
 * lobby (todas las pantallas antes del partido) repite {@code Musica_Lobby}; el partido repite
 * {@code Musica_Partido}; al elegir un personaje suena su canción una sola vez y después vuelve el
 * lobby. Si no hay sonido o falta un archivo, el juego sigue sin música y se registra el aviso.
 * Con {@link #toggleMute} (tecla M en cualquier pantalla) se silencia todo: la música sigue
 * avanzando sin sonido y el efecto del gol no suena.
 */
public final class MusicPlayer {

    /** Carpeta de las pistas, dentro de la carpeta del proyecto. */
    public static final String MUSIC_FOLDER = ImageLoader.RESOURCES_FOLDER + "Musica/";

    private static final String LOBBY_TRACK = "Musica_Lobby";
    private static final String MATCH_TRACK = "Musica_Partido";
    private static final String GOAL_EFFECT = "Gol";

    private static Clip clip;
    private static String currentTrack = "";
    private static boolean oneShot;
    private static boolean lobbyScreen;
    /** Posición (en cuadros) donde quedó el lobby cuando una canción de personaje lo interrumpió. */
    private static int lobbyFrame;
    /** true mientras el juego está silenciado (tecla M). */
    private static boolean muted;

    private MusicPlayer() {
    }

    /** Pantalla previa al partido: suena el lobby, salvo que una canción de personaje esté sonando. */
    public static synchronized void enterLobby() {
        lobbyScreen = true;
        if (!oneShot && !LOBBY_TRACK.equals(currentTrack)) {
            play(LOBBY_TRACK, true);
        }
    }

    /** Pantalla del partido: suena la música del partido en bucle. */
    public static synchronized void enterMatch() {
        lobbyScreen = false;
        lobbyFrame = 0;
        play(MATCH_TRACK, true);
    }

    /**
     * Reproduce una canción de personaje una sola vez, sustituyendo a la que esté sonando.
     * Sin canción (null) no cambia nada.
     *
     * @param song nombre del archivo en {@value #MUSIC_FOLDER}, sin extensión
     */
    public static synchronized void playSong(String song) {
        if (song != null) {
            if (clip != null && LOBBY_TRACK.equals(currentTrack)) {
                lobbyFrame = clip.getFramePosition();
            }
            play(song, false);
        }
    }

    /**
     * Silencia o devuelve el sonido de todo el juego (música, canciones y efectos).
     * @return true si quedó silenciado
     */
    public static synchronized boolean toggleMute() {
        muted = !muted;
        applyMute(clip);
        return muted;
    }

    public static synchronized boolean isMuted() {
        return muted;
    }

    /**
     * Silencia (o no) una pista según {@link #muted}: con el control MUTE si la línea lo tiene;
     * si no, bajando la ganancia al mínimo.
     */
    private static void applyMute(Clip target) {
        if (target == null) {
            return;
        }
        if (target.isControlSupported(BooleanControl.Type.MUTE)) {
            ((BooleanControl) target.getControl(BooleanControl.Type.MUTE)).setValue(muted);
        } else if (target.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) target.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(muted ? gain.getMinimum() : Math.min(0f, gain.getMaximum()));
        }
    }

    /**
     * Suena el efecto del gol encima de la música que esté sonando, sin cambiarla. Cada efecto
     * tiene su propio canal y se libera al terminar.
     */
    public static synchronized void playGoal() {
        if (muted) {
            return;
        }
        File file = ImageLoader.projectFile(MUSIC_FOLDER + GOAL_EFFECT + ".wav");
        if (!file.isFile()) {
            Log.warning("MusicPlayer.playGoal", "No se encontró el efecto " + file.getPath());
            return;
        }
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
            Clip effect = AudioSystem.getClip();
            effect.open(in);
            effect.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    effect.close();
                }
            });
            effect.start();
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException e) {
            Log.warning("MusicPlayer.playGoal", "No se pudo reproducir " + file.getPath() + ": " + e);
        }
    }

    private static void play(String track, boolean loop) {
        play(track, loop, 0);
    }

    private static void play(String track, boolean loop, int startFrame) {
        close();
        File file = ImageLoader.projectFile(MUSIC_FOLDER + track + ".wav");
        if (!file.isFile()) {
            Log.warning("MusicPlayer.play", "No se encontró la música " + file.getPath());
            return;
        }
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
            Clip newClip = AudioSystem.getClip();
            newClip.open(in);
            newClip.addLineListener(event -> onLineEvent(newClip, event));
            clip = newClip;
            currentTrack = track;
            oneShot = !loop;
            newClip.setFramePosition(startFrame);
            applyMute(newClip);
            if (loop) {
                newClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            newClip.start();
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException e) {
            Log.warning("MusicPlayer.play", "No se pudo reproducir " + file.getPath() + ": " + e);
            close();
        }
    }

    /** Cuando una canción de personaje termina sola, vuelve el lobby si seguimos en sus pantallas. */
    private static synchronized void onLineEvent(Clip source, LineEvent event) {
        if (event.getType() != LineEvent.Type.STOP || source != clip || !oneShot) {
            return;
        }
        close();
        if (lobbyScreen) {
            play(LOBBY_TRACK, true, lobbyFrame);
            lobbyFrame = 0;
        }
    }

    private static void close() {
        if (clip != null) {
            Clip old = clip;
            clip = null;
            currentTrack = "";
            oneShot = false;
            old.stop();
            old.close();
        }
    }
}
