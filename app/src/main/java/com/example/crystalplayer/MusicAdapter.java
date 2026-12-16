package com.example.crystalplayer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.ViewHolder> {
    interface Click { void run(int position); }
    private final ArrayList<String> titles;
    private final Click play, favorite, share;
    MusicAdapter(ArrayList<String> titles, Click play, Click favorite, Click share) {
        this.titles = titles; this.play = play; this.favorite = favorite; this.share = share;
    }
    @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_music, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull ViewHolder h, int p) {
        h.title.setText(titles.get(p));
        h.itemView.setOnClickListener(v -> { int x=h.getBindingAdapterPosition(); if(x!=RecyclerView.NO_POSITION) play.run(x); });
        h.favorite.setOnClickListener(v -> { int x=h.getBindingAdapterPosition(); if(x!=RecyclerView.NO_POSITION) favorite.run(x); });
        h.share.setOnClickListener(v -> { int x=h.getBindingAdapterPosition(); if(x!=RecyclerView.NO_POSITION) share.run(x); });
    }
    @Override public int getItemCount() { return titles.size(); }
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title; ImageButton favorite, share;
        ViewHolder(@NonNull View v) { super(v); title=v.findViewById(R.id.tvMusicTitle); favorite=v.findViewById(R.id.btnFavorite); share=v.findViewById(R.id.btnShare); }
    }
}
