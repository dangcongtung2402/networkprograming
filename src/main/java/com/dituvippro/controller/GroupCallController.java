package com.dituvippro.controller;

import com.dituvippro.audio.GroupAudioCallEngine;
import com.dituvippro.client.ClientEventDispatcher;
import com.dituvippro.client.ClientSession;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.model.GroupCallSession;
import com.dituvippro.model.GroupMemberRemovedEvent;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Request;
import com.dituvippro.util.AsyncErrors;
import com.dituvippro.util.SceneManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicBoolean;

public class GroupCallController implements DisposableController {
    @FXML private Label groupNameLabel;
    @FXML private Label participantCountLabel;
    @FXML private Label callStatusLabel;
    @FXML private HBox incomingActions;
    @FXML private HBox activeActions;
    @FXML private Button micBtn;
    @FXML private Button speakerBtn;

    private GroupCallSession session;
    @FXML private javafx.scene.layout.VBox videoHolder;
    private com.dituvippro.component.CallVideoPane camera;
    private final javafx.animation.PauseTransition deadline=new javafx.animation.PauseTransition(Duration.seconds(45));
    private Runnable onCloseCallback;
    private final GroupAudioCallEngine audioEngine = new GroupAudioCallEngine();
    private final AtomicBoolean disposed = new AtomicBoolean();
    private final AtomicBoolean sendErrorShown = new AtomicBoolean();
    private Timeline timer;
    private final com.dituvippro.audio.IncomingRing ring=new com.dituvippro.audio.IncomingRing();
    private int seconds;
    private boolean audioStarted;
    private ClientEventDispatcher.Subscription stateSubscription;
    private ClientEventDispatcher.Subscription endedSubscription;
    private ClientEventDispatcher.Subscription audioSubscription;
    private ClientEventDispatcher.Subscription removedSubscription;

    public void initOutgoing(GroupCallSession session, Runnable onClose) {
        initializeSession(session, onClose);
        showActiveActions();
        startAudio();
    }

    public void initIncoming(GroupCallSession session, Runnable onClose) {
        initializeSession(session, onClose);
        ring.start();
        incomingActions.setVisible(true);
        incomingActions.setManaged(true);
        activeActions.setVisible(false);
        activeActions.setManaged(false);
        callStatusLabel.setText(session.video?"Lời mời gọi video nhóm · Camera ban đầu tắt":"Lời mời gọi thoại nhóm");
        deadline.setOnFinished(e->onRejectCall());
        deadline.play();
    }

    private void initializeSession(GroupCallSession session, Runnable onClose) {
        if (session == null) throw new IllegalArgumentException("Phiên gọi nhóm không hợp lệ.");
        this.session = session;
        this.onCloseCallback = onClose;
        groupNameLabel.setText(session.getGroupName());
        updateSession(session);
        registerListeners();
    }

    private void registerListeners() {
        stateSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.GROUP_CALL_STATE, packet -> {
            GroupCallSession updated = packet.getDataAs(GroupCallSession.class);
            if (matches(updated)) updateSession(updated);
        });
        endedSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.GROUP_CALL_ENDED, packet -> {
            GroupCallSession ended = packet.getDataAs(GroupCallSession.class);
            if (matches(ended)) {
                SceneManager.showToast("Cuộc gọi nhóm đã kết thúc.", false);
                closeCall();
            }
        });
        audioSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.GROUP_CALL_AUDIO_FRAME, packet -> {
            Request.GroupCallAudioFrame frame = packet.getDataAs(Request.GroupCallAudioFrame.class);
            if (frame != null && session != null && frame.getCallId() == session.getCallId()
                    && frame.isValidServerFrame(8_192)) {
                audioEngine.play(frame.getSenderId(), frame.decodeAudio());
            }
        });
        removedSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.GROUP_MEMBER_REMOVED, packet -> {
            GroupMemberRemovedEvent removed = packet.getDataAs(GroupMemberRemovedEvent.class);
            int currentUserId = ClientSession.getInstance().getCurrentUser().getId();
            if (removed != null && session != null
                    && removed.getConversationId() == session.getConversationId()
                    && removed.getRemovedUserId() == currentUserId) {
                closeCall();
            }
        });
    }

    private boolean matches(GroupCallSession other) {
        return other != null && session != null && other.getCallId() == session.getCallId();
    }

    @FXML
    public void onAcceptCall() {
        ring.close();deadline.stop();
        Request.GroupCallSignalRequest request = signal();
        NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(PacketType.GROUP_CALL_JOIN, request))
                .thenAccept(response -> Platform.runLater(() -> {
                    if (!response.isSuccess()) {
                        SceneManager.showToast(response.getMessage(), true);
                        closeCall();
                        return;
                    }
                    if(disposed.get())return;
                    GroupCallSession joined = response.getDataAs(GroupCallSession.class);
                    if (joined != null) updateSession(joined);
                    showActiveActions();
                    startAudio();
                })).exceptionally(ex -> {
                    Platform.runLater(() -> {
                        SceneManager.showToast("Không thể tham gia cuộc gọi: " + AsyncErrors.message(ex), true);
                        closeCall();
                    });
                    return null;
                });
    }

    @FXML
    public void onRejectCall() {
        sendSignal(PacketType.GROUP_CALL_REJECT);
        closeCall();
    }

    @FXML
    public void onLeaveCall() {
        sendSignal(PacketType.GROUP_CALL_LEAVE);
        closeCall();
    }

    @FXML
    public void onToggleMic() {
        audioEngine.setMuted(!audioEngine.isMuted());
        micBtn.setText(audioEngine.isMuted() ? "Bật Mic" : "Tắt Mic");
        micBtn.getStyleClass().setAll("button",audioEngine.isMuted()?"danger":"soft");
    }

    @FXML
    public void onToggleSpeaker() {
        audioEngine.setSpeakerMuted(!audioEngine.isSpeakerMuted());
        speakerBtn.setText(audioEngine.isSpeakerMuted() ? "Bật loa" : "Tắt loa");
        speakerBtn.getStyleClass().setAll("button",audioEngine.isSpeakerMuted()?"danger":"soft");
    }

    private void showActiveActions() {
        incomingActions.setVisible(false);
        incomingActions.setManaged(false);
        activeActions.setVisible(true);
        activeActions.setManaged(true);
    }

    private void startAudio() {
        if (audioStarted || disposed.get()) return;
        if(session.video){
            camera=new com.dituvippro.component.CallVideoPane(session.getCallId(),session.getConversationId(),PacketType.GROUP_VIDEO,false);
            videoHolder.getChildren().setAll(camera);
        }
        startTimer();
        prepareAudio.run();
        audioStarted=true;
        micBtn.setDisable(true);speakerBtn.setDisable(true);
        Thread.startVirtualThread(()->{
            try {
                if(disposed.get())return;
                audioEngine.start(this::sendAudioFrame);
                if(disposed.get()){audioEngine.close();return;}
                Platform.runLater(()->{
                    if(disposed.get())return;
                    micBtn.setDisable(false);speakerBtn.setDisable(false);

                    refreshLabels();
                });
            }catch(Exception ex){
                Platform.runLater(()->{
                    if(disposed.get())return;
                    SceneManager.showToast("Không mở được micro/loa. "+ex.getMessage(),true);
                    if(session.video)return;
                    sendSignal(PacketType.GROUP_CALL_LEAVE);
                    closeCall();
                });
            }
        });
    }

    Runnable prepareAudio=()->{};
    private void sendAudioFrame(byte[] bytes) {
        Request.GroupCallAudioFrame frame = new Request.GroupCallAudioFrame(
                session.getCallId(), Base64.getEncoder().encodeToString(bytes));
        try {
            NetworkClient.getInstance().sendPacket(
                    Packet.createRequest(PacketType.GROUP_CALL_AUDIO_FRAME, frame));
        } catch (IOException ex) {
            if (sendErrorShown.compareAndSet(false, true)) {
                Platform.runLater(() -> SceneManager.showToast("Mất luồng âm thanh cuộc gọi nhóm.", true));
            }
        }
    }

    private Request.GroupCallSignalRequest signal() {
        return new Request.GroupCallSignalRequest(session.getCallId(), session.getConversationId());
    }

    private void sendSignal(PacketType type) {
        if (session == null) return;
        NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(type, signal()))
                .exceptionally(ex -> null);
    }

    private void updateSession(GroupCallSession updated) {
        this.session = updated;
        groupNameLabel.setText(updated.getGroupName());
        refreshLabels();
    }

    private void refreshLabels() {
        if (session == null) return;
        int count = session.getParticipantIds().size();
        participantCountLabel.setText(GroupCallStatus.participantText(count));
        if (audioStarted) callStatusLabel.setText(GroupCallStatus.statusText(count > 1, seconds));
    }

    private void startTimer() {
        if (timer != null) timer.stop();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            seconds++;
            if(seconds>=45 && session.getParticipantIds().size()<2){onLeaveCall();return;}
            refreshLabels();
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void closeCall() {
        dispose();
        if (onCloseCallback != null) {
            Runnable callback = onCloseCallback;
            onCloseCallback = null;
            callback.run();
        }
    }

    @Override
    public void dispose() {
        ring.close();deadline.stop();
        if (!disposed.compareAndSet(false, true)) return;
        if (timer != null) timer.stop();
        if(camera!=null)camera.close();
        Thread.startVirtualThread(audioEngine::close);
        if (stateSubscription != null) stateSubscription.close();
        if (endedSubscription != null) endedSubscription.close();
        if (audioSubscription != null) audioSubscription.close();
        if (removedSubscription != null) removedSubscription.close();
    }
}
