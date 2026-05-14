package com.example.shaalevikas;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Locale;

public class NeedAdapter extends RecyclerView.Adapter<NeedAdapter.NeedViewHolder> {
    public static final int MODE_NEEDS = 0;
    public static final int MODE_IMPACT = 1;
    public static final int MODE_HALL = 2;

    public interface NeedActionListener {
        void onEditNeed(Need need);
        void onDeleteNeed(Need need);
        void onPledgeNeed(Need need);
        void onUploadAfterPhoto(Need need);
    }

    private List<Need> needs;
    private boolean isAdmin;
    private int mode;
    private final NeedActionListener listener;
    private static final LruCache<String, Bitmap> IMAGE_CACHE = new LruCache<>(24);

    public NeedAdapter(List<Need> needs, boolean isAdmin, int mode, NeedActionListener listener) {
        this.needs = needs;
        this.isAdmin = isAdmin;
        this.mode = mode;
        this.listener = listener;
    }

    public void update(List<Need> needs, boolean isAdmin, int mode) {
        this.needs = needs;
        this.isAdmin = isAdmin;
        this.mode = mode;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return mode;
    }

    @NonNull
    @Override
    public NeedViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = R.layout.item_need_card;
        if (viewType == MODE_IMPACT) {
            layout = R.layout.item_impact_card;
        } else if (viewType == MODE_HALL) {
            layout = R.layout.item_hall_fame_card;
        }
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new NeedViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NeedViewHolder holder, int position) {
        Need need = needs.get(position);
        if (mode == MODE_HALL) {
            holder.rankText.setText(position < 3 ? "★" : "#" + (position + 1));
            holder.donorText.setText(safeText(need.donors, "Supporter"));
            holder.amountText.setText(String.format(Locale.getDefault(), "Rs. %.0f", need.amountCollected));
            return;
        }

        holder.titleText.setText(need.title);
        holder.descriptionText.setText(need.description);

        if (mode == MODE_IMPACT) {
            boolean hasBefore = hasImage(need.beforeImageUrl, need.beforeImageBase64);
            boolean hasAfter = hasImage(need.afterImageUrl, need.afterImageBase64);
            holder.beforeHeaderText.setVisibility(hasBefore ? View.VISIBLE : View.GONE);
            holder.beforeImage.setVisibility(hasBefore ? View.VISIBLE : View.GONE);
            holder.afterHeaderText.setVisibility(hasAfter ? View.VISIBLE : View.GONE);
            holder.afterImage.setVisibility(hasAfter ? View.VISIBLE : View.GONE);
            if (hasBefore) {
                loadImage(holder.beforeImage, need.beforeImageUrl, need.beforeImageBase64);
            } else {
                holder.beforeImage.setImageDrawable(null);
            }
            if (hasAfter) {
                loadImage(holder.afterImage, need.afterImageUrl, need.afterImageBase64);
            } else {
                holder.afterImage.setImageDrawable(null);
            }
            holder.uploadAfterButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            holder.uploadAfterButton.setOnClickListener(v -> listener.onUploadAfterPhoto(need));
            return;
        }

        holder.amountText.setText(String.format(Locale.getDefault(), "Raised Rs. %.0f of Rs. %.0f", need.amountCollected, need.costEstimate));
        holder.progressBar.setProgress(need.progressPercent());
        holder.progressText.setText(need.progressPercent() + "% of funds collected");
        holder.editButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        holder.deleteButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        boolean completed = need.progressPercent() >= 100;
        holder.pledgeButton.setVisibility(isAdmin ? View.GONE : View.VISIBLE);
        holder.pledgeButton.setEnabled(!completed);
        holder.pledgeButton.setText(completed ? "Amount Collected" : "Pledge to Help");
        holder.editButton.setOnClickListener(v -> listener.onEditNeed(need));
        holder.deleteButton.setOnClickListener(v -> listener.onDeleteNeed(need));
        holder.pledgeButton.setOnClickListener(v -> {
            if (!completed) {
                listener.onPledgeNeed(need);
            }
        });
    }

    @Override
    public int getItemCount() {
        return needs.size();
    }

    private void loadImage(ImageView imageView, String url, String base64) {
        if (base64 != null && !base64.trim().isEmpty()) {
            String key = String.valueOf(base64.hashCode());
            Bitmap cached = IMAGE_CACHE.get(key);
            if (cached != null) {
                imageView.setImageBitmap(cached);
                return;
            }
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inPreferredConfig = Bitmap.Config.RGB_565;
                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
                if (bitmap != null) {
                    IMAGE_CACHE.put(key, bitmap);
                    imageView.setImageBitmap(bitmap);
                    return;
                }
            } catch (IllegalArgumentException ignored) {
                imageView.setImageResource(R.drawable.ic_add_photo);
                return;
            }
            imageView.setImageResource(R.drawable.ic_add_photo);
            return;
        }
        if (url == null || url.trim().isEmpty()) {
            imageView.setImageResource(R.drawable.ic_add_photo);
            return;
        }
        Glide.with(imageView.getContext()).load(url).centerCrop().into(imageView);
    }

    private boolean hasImage(String url, String base64) {
        return (base64 != null && !base64.trim().isEmpty()) || (url != null && !url.trim().isEmpty());
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    static class NeedViewHolder extends RecyclerView.ViewHolder {
        ImageView needImage;
        ImageView beforeImage;
        ImageView afterImage;
        View impactRow;
        TextView rankText;
        TextView titleText;
        TextView descriptionText;
        TextView beforeHeaderText;
        TextView afterHeaderText;
        TextView amountText;
        TextView progressText;
        TextView donorText;
        ProgressBar progressBar;
        Button editButton;
        Button deleteButton;
        Button pledgeButton;
        Button uploadAfterButton;

        NeedViewHolder(@NonNull View itemView) {
            super(itemView);
            needImage = itemView.findViewById(R.id.needImage);
            beforeImage = itemView.findViewById(R.id.beforeImage);
            afterImage = itemView.findViewById(R.id.afterImage);
            impactRow = itemView.findViewById(R.id.impactRow);
            rankText = itemView.findViewById(R.id.rankText);
            titleText = itemView.findViewById(R.id.titleText);
            descriptionText = itemView.findViewById(R.id.descriptionText);
            beforeHeaderText = itemView.findViewById(R.id.beforeHeaderText);
            afterHeaderText = itemView.findViewById(R.id.afterHeaderText);
            amountText = itemView.findViewById(R.id.amountText);
            progressText = itemView.findViewById(R.id.progressText);
            donorText = itemView.findViewById(R.id.donorText);
            progressBar = itemView.findViewById(R.id.progressBar);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
            pledgeButton = itemView.findViewById(R.id.pledgeButton);
            uploadAfterButton = itemView.findViewById(R.id.uploadAfterButton);
        }
    }
}
