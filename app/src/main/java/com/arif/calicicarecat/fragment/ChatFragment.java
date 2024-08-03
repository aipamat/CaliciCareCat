package com.arif.calicicarecat.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import androidx.fragment.app.Fragment;

import com.arif.calicicarecat.R;
import com.arif.calicicarecat.SearchDoctorActivity;

public class ChatFragment extends Fragment {
    ImageButton searchButton;

    public ChatFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        // Initialize the ImageButton
        searchButton = view.findViewById(R.id.main_search_btn);

        // Set onClickListener
        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start SearchDoctorActivity
                Intent intent = new Intent(getActivity(), SearchDoctorActivity.class);
                startActivity(intent);
            }
        });

        return view;
    }
}
