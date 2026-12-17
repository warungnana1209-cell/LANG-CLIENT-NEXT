package com.langclient.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public final class UiPopup {
    private UiPopup() {}

    public interface OnServerAddedListener {
        void onServerAdded(String host, int port, boolean setActive);
    }

    public interface OnConfirmListener {
        void onConfirm();
    }

    public static void showAddServer(Activity activity, OnServerAddedListener listener) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_add_server, null, false);
        EditText etHost = view.findViewById(R.id.et_dialog_host);
        EditText etPort = view.findViewById(R.id.et_dialog_port);
        CheckBox cbActive = view.findViewById(R.id.cb_set_active_server);
        Button btnCancel = view.findViewById(R.id.btn_dialog_cancel);
        Button btnSave = view.findViewById(R.id.btn_dialog_save);

        etPort.setText(String.valueOf(ClientConfig.DEFAULT_SERVER_PORT));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(view)
                .setCancelable(true)
                .create();

        styleTransparentWindow(dialog);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String host = etHost.getText().toString().trim();
            String portRaw = etPort.getText().toString().trim();
            if (host.isEmpty()) {
                Toast.makeText(activity, "IP server wajib diisi.", Toast.LENGTH_SHORT).show();
                return;
            }
            int port = ClientConfig.DEFAULT_SERVER_PORT;
            if (!portRaw.isEmpty()) {
                try {
                    port = Integer.parseInt(portRaw);
                } catch (NumberFormatException e) {
                    Toast.makeText(activity, "Port tidak valid.", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            if (port < 1 || port > 65535) {
                Toast.makeText(activity, "Port harus antara 1 - 65535.", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            if (listener != null) {
                listener.onServerAdded(host, port, cbActive.isChecked());
            }
        });

        dialog.show();
    }

    public static void showConfirmConnect(
            Activity activity,
            String host,
            int port,
            String nickname,
            OnConfirmListener onConnect
    ) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_add_server, null, false);
        // Reuse panel styling for compact confirmation card
        view.findViewById(R.id.et_dialog_host).setVisibility(View.GONE);
        view.findViewById(R.id.et_dialog_port).setVisibility(View.GONE);
        view.findViewById(R.id.cb_set_active_server).setVisibility(View.GONE);

        TextView title = view.findViewById(android.R.id.text1);
        // Fallback by traversing children safely
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) view;
            if (vg.getChildCount() >= 2 && vg.getChildAt(0) instanceof TextView && vg.getChildAt(1) instanceof TextView) {
                ((TextView) vg.getChildAt(0)).setText("Connect ke Server");
                ((TextView) vg.getChildAt(1)).setText(
                        host + ":" + port
                                + "\nNickname: " + nickname
                                + "\nEngine: " + ClientConfig.LOCKED_SAMP_ENGINE_PACKAGE
                );
            }
        }
        if (title != null) {
            title.setText("Connect ke Server");
        }

        Button btnCancel = view.findViewById(R.id.btn_dialog_cancel);
        Button btnSave = view.findViewById(R.id.btn_dialog_save);
        btnCancel.setText("Tutup");
        btnSave.setText("Connect");

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(view)
                .setCancelable(true)
                .create();
        styleTransparentWindow(dialog);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            dialog.dismiss();
            if (onConnect != null) onConnect.onConfirm();
        });

        dialog.show();
    }

    private static void styleTransparentWindow(AlertDialog dialog) {
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }
}
