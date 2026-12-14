package com.dituvippro.controller;

import com.dituvippro.audio.AudioCallEngine;
import com.dituvippro.client.ClientEventDispatcher;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.AvatarView;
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

public class CallController implements DisposableController {
    @FXML private AvatarView callAvatar;
    @FXML private Label callerNameLabel;
    @FXML private Label callStatusLabel;
    @FXML private HBox incomingActions;
    @FXML private HBox activeActions;
    @FXML private Button micBtn;
    @FXML private Button speakerBtn;

    @FXML private javafx.scene.layout.VBox surface,videoHolder;
    private com.dituvippro.component.CallVideoPane videoPane;
    private boolean video;
    private volatile boolean disposed;
    private javafx.animation.PauseTransition timeout;
    private int callId;
    private int otherUserId;
    private Runnable onCloseCallback;
    private Timeline timer;
    private final com.dituvippro.audio.IncomingRing ring=new com.dituvippro.audio.IncomingRing();
    private int seconds;
    private boolean connected;
    private final AudioCallEngine audioEngine = new AudioCallEngine();
    private final AtomicBoolean sendErrorShown = new AtomicBoolean();
    private ClientEventDispatcher.Subscription acceptSubscription;
    private ClientEventDispatcher.Subscription rejectSubscription;
    private ClientEventDispatcher.Subscription endSubscription;
    private ClientEventDispatcher.Subscription audioSubscription;

    public void initIncomingCall(int callId, int callerId, String callerName,
                                 String callerAvatar, String callType, Runnable onClose) {
        video="VIDEO".equals(callType);
        initializeSession(callId, callerId, callerName, callerAvatar, onClose);
        callStatusLabel.setText(video?"Cuộc gọi video · Camera ban đầu tắt":"Đang gọi thoại cho bạn…");
        ring.start();
        incomingActions.setVisible(true);
        incomingActions.setManaged(true);
        activeActions.setVisible(false);
        activeActions.setManaged(false);
    }

    public void initOutgoingCall(int callId, int receiverId, String receiverName,
                                 String receiverAvatar, boolean video,Runnable onClose) {
        this.video=video;
        initializeSession(callId, receiverId, receiverName, receiverAvatar, onClose);
        callStatusLabel.setText(video?"Đang gọi video…":"Đang đổ chuông…");
        timeout=new javafx.animation.PauseTransition(Duration.seconds(45));
        timeout.setOnFinished(e->{if(!connected)onEndCall();});
        timeout.play();
        incomingActions.setVisible(false);
        incomingActions.setManaged(false);
        activeActions.setVisible(true);
        activeActions.setManaged(true);
        micBtn.setDisable(true);
        speakerBtn.setDisable(true);
    }

    private void initializeSession(int callId, int otherUserId, String name,
                                   String avatar, Runnable onClose) {
        this.callId = callId;
        this.otherUserId = otherUserId;
        this.onCloseCallback = onClose;
        String displayName = name == null || name.isBlank() ? "Người dùng" : name;
        callerNameLabel.setText(displayName);
        callAvatar.setUser(otherUserId, displayName, avatar, true);
        registerRealtimeListeners();
    }

    private void registerRealtimeListeners() {
        acceptSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.CALL_ACCEPT, packet -> {
            Request.CallSignalRequest signal = packet.getDataAs(Request.CallSignalRequest.class);
            if (matches(signal)) startConnectedCall();
        });
        rejectSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.CALL_REJECT, packet -> {
            Request.CallSignalRequest signal = packet.getDataAs(Request.CallSignalRequest.class);
            if (matches(signal)) {
                SceneManager.showToast("Cuộc gọi đã bị từ chối.", true);
                closeCall();
            }
        });
        endSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.CALL_END, packet -> {
            Request.CallSignalRequest signal = packet.getDataAs(Request.CallSignalRequest.class);
            if (matches(signal)) closeCall();
        });
        audioSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.CALL_AUDIO_FRAME, packet -> {
            Request.CallAudioFrame frame = packet.getDataAs(Request.CallAudioFrame.class);
            if (frame != null && frame.getCallId() == callId && frame.isValid(8_192)) {
                audioEngine.play(frame.decodeAudio());
            }
        });
    }

    private boolean matches(Request.CallSignalRequest signal) {
        return signal != null && signal.getCallId() == callId;
    }

    @FXML
    public void onAcceptCall() {
        ring.close();
        incomingActions.setDisable(true);
        Request.CallSignalRequest request = signal("ANSWER");
        NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(PacketType.CALL_ACCEPT, request))
                .thenAccept(response -> Platform.runLater(() -> {
                    if (response.isSuccess()) startConnectedCall();
                    else { SceneManager.showToast(response.getMessage(), true); closeCall(); }
                })).exceptionally(ex -> {
                    Platform.runLater(() -> { SceneManager.showToast("Không thể nhận cuộc gọi: " + AsyncErrors.message(ex), true); closeCall(); });
                    return null;
                });
    }

    @FXML
    public void onRejectCall() {
        sendSignal(PacketType.CALL_REJECT, "REJECT");
        closeCall();
    }

    @FXML
    public void onEndCall() {
        sendSignal(PacketType.CALL_END, "END");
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

    private void startConnectedCall() {
        if(connected || disposed)return;
        if(timeout!=null)timeout.stop();
        prepareAudio.run();
        connected=true;
        com.dituvippro.component.Ui.show(incomingActions,false);
        com.dituvippro.component.Ui.show(activeActions,true);
        micBtn.setDisable(true);speakerBtn.setDisable(true);
        if(video){
            com.dituvippro.component.Ui.show(callAvatar,false);
            videoPane=new com.dituvippro.component.CallVideoPane(callId,otherUserId);
            videoHolder.getChildren().setAll(videoPane);
            com.dituvippro.component.Ui.show(videoHolder,true);
        }
        startTimer();
        Thread.startVirtualThread(()->{
            if(disposed)return;
            try{
                audioEngine.start(this::sendAudioFrame);
                if(disposed){audioEngine.close();return;}
                Platform.runLater(()->{micBtn.setDisable(false);speakerBtn.setDisable(false);});
            }catch(Exception e){
                Platform.runLater(()->{
                    if(disposed)return;
                    SceneManager.showToast("Không mở được micro/loa: "+e.getMessage(),true);
                    if(!video){sendSignal(PacketType.CALL_END,"AUDIO_DEVICE_ERROR");closeCall();}
                    else{micBtn.setText("Không có mic");speakerBtn.setText("Không có loa");}
                });
            }
        });
    }

    Runnable prepareAudio=()->{};
    private void sendAudioFrame(byte[] bytes) {
        Request.CallAudioFrame frame = new Request.CallAudioFrame(callId, otherUserId,
                Base64.getEncoder().encodeToString(bytes));
        try {
            NetworkClient.getInstance().sendPacket(Packet.createRequest(PacketType.CALL_AUDIO_FRAME, frame));
        } catch (IOException e) {
            if (sendErrorShown.compareAndSet(false, true)) {
                Platform.runLater(() -> SceneManager.showToast("Mất luồng âm thanh cuộc gọi.", true));
            }
        }
    }

    private Request.CallSignalRequest signal(String value) {
        Request.CallSignalRequest request = new Request.CallSignalRequest();
        request.setCallId(callId);
        request.setReceiverId(otherUserId);
        request.setCallType(video?"VIDEO":"AUDIO");
        request.setSignal(value);
        request.setDurationSeconds(seconds);
        return request;
    }

    private void sendSignal(PacketType type, String value) {
        NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(type, signal(value))).exceptionally(ex -> null);
    }

    private void startTimer() {
        if (timer != null) timer.stop();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            seconds++;
            callStatusLabel.setText(String.format("Đang đàm thoại • %02d:%02d", seconds / 60, seconds % 60));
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
        ring.close();
        disposed=true;
        if(timeout!=null)timeout.stop();
        if(videoPane!=null)videoPane.close();
        if (timer != null) timer.stop();
        Thread.startVirtualThread(audioEngine::close);
        if (acceptSubscription != null) acceptSubscription.close();
        if (rejectSubscription != null) rejectSubscription.close();
        if (endSubscription != null) endSubscription.close();
        if (audioSubscription != null) audioSubscription.close();
    }
}
