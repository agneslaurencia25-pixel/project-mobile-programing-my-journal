package com.example.myjournal.ui.accessibility;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.myjournal.R;
import com.google.android.material.button.MaterialButton;

public class AccessibilityFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_accessibility, container, false);

        MaterialButton btnSmall  = view.findViewById(R.id.font_size_small);
        MaterialButton btnNormal = view.findViewById(R.id.font_size_normal);
        MaterialButton btnLarge  = view.findViewById(R.id.font_size_large);
        TextView preview         = view.findViewById(R.id.font_preview);

        SharedPreferences prefs = requireContext().getSharedPreferences("accessibility_prefs", Context.MODE_PRIVATE);
        float current = prefs.getFloat("font_scale", 1.0f);
        highlight(btnSmall, btnNormal, btnLarge, current);
        updatePreview(preview, current);

        View.OnClickListener listener = v -> {
            float scale = 1.0f;
            if (v.getId() == R.id.font_size_small)      scale = 0.85f;
            else if (v.getId() == R.id.font_size_large) scale = 1.20f;
            prefs.edit().putFloat("font_scale", scale).apply();
            requireActivity().recreate();
        };
        btnSmall.setOnClickListener(listener);
        btnNormal.setOnClickListener(listener);
        btnLarge.setOnClickListener(listener);

        return view;
    }

    private void highlight(MaterialButton small, MaterialButton normal, MaterialButton large, float scale) {
        small.setStrokeWidth(scale < 0.9f ? 6 : 2);
        normal.setStrokeWidth(scale >= 0.9f && scale <= 1.1f ? 6 : 2);
        large.setStrokeWidth(scale > 1.1f ? 6 : 2);
    }

    private void updatePreview(TextView preview, float scale) {
        float base = 16f;
        preview.setTextSize(base * scale);
    }
}
