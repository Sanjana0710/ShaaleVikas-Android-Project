package com.example.shaalevikas;

public class Need {
    public String id;
    public String title;
    public String description;
    public String needImageUrl;
    public String beforeImageUrl;
    public String afterImageUrl;
    public String needImageBase64;
    public String beforeImageBase64;
    public String afterImageBase64;
    public String donors;
    public double costEstimate;
    public double amountCollected;

    public Need() {
    }

    public int progressPercent() {
        if (costEstimate <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.round((amountCollected / costEstimate) * 100));
    }
}
