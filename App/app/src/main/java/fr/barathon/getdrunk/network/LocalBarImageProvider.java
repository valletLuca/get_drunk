package fr.barathon.getdrunk.network;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import fr.barathon.getdrunk.R;

/**
 * LocalBarImageProvider - A reliable image provider that uses local stock
 * images
 * instead of scraping from the web
 */
public class LocalBarImageProvider {
    private static final String TAG = "LocalBarImageProvider";
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final Map<String, Bitmap> imageCache = new HashMap<>();

    // Asset directory containing bar images
    private static final String ASSETS_BAR_IMAGES_DIR = "bar_images";
    private static List<String> availableImages = null;

    /**
     * Load a bar image and display it in the provided ImageView
     * Uses local resources instead of network requests
     * 
     * @param context   App context for resource access
     * @param barName   Name of the bar (used for consistent image selection)
     * @param imageView ImageView to display the image
     */
    public static void loadBarImage(Context context, String barName, ImageView imageView) {
        // Check cache first
        String cacheKey = barName;
        if (imageCache.containsKey(cacheKey)) {
            imageView.setImageBitmap(imageCache.get(cacheKey));
            return;
        }

        // Set placeholder first
        imageView.setImageResource(R.drawable.ic_bar_placeholder);

        // Load image on background thread
        executor.execute(() -> {
            try {
                // Ensure we've loaded the list of available images
                if (availableImages == null) {
                    initializeImageList(context);
                }

                if (availableImages.isEmpty()) {
                    Log.e(TAG, "No bar images available in assets");
                    return;
                }

                // Deterministically select an image based on bar name to ensure
                // the same bar always gets the same image
                int imageIndex = Math.abs(barName.hashCode()) % availableImages.size();
                String imagePath = availableImages.get(imageIndex);

                // Load the image from assets
                AssetManager assetManager = context.getAssets();
                InputStream is = assetManager.open(ASSETS_BAR_IMAGES_DIR + "/" + imagePath);
                Bitmap bitmap = BitmapFactory.decodeStream(is);
                is.close();

                // Cache it
                if (bitmap != null) {
                    imageCache.put(cacheKey, bitmap);

                    // Update UI on main thread
                    mainHandler.post(() -> {
                        imageView.setImageBitmap(bitmap);
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading image: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Initialize the list of available bar images from assets
     */
    private static void initializeImageList(Context context) throws IOException {
        availableImages = new ArrayList<>();
        AssetManager assetManager = context.getAssets();
        String[] imageFiles = assetManager.list(ASSETS_BAR_IMAGES_DIR);

        if (imageFiles != null) {
            for (String file : imageFiles) {
                if (file.endsWith(".jpg") || file.endsWith(".jpeg") || file.endsWith(".png")) {
                    availableImages.add(file);
                }
            }
        }

        Log.d(TAG, "Loaded " + availableImages.size() + " bar images from assets");
    }

    /**
     * Same as loadBarImage but with coordinates ignored (for compatibility with the
     * original API)
     */
    public static void loadBarImage(Context context, String barName, double latitude, double longitude,
            ImageView imageView) {
        loadBarImage(context, barName, imageView);
    }

    /**
     * Clean up resources
     */
    public static void shutdown() {
        executor.shutdown();
        imageCache.clear();
    }
}