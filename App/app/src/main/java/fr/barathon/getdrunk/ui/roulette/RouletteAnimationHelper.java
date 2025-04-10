/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.HorizontalScrollView;

import java.util.List;
import java.util.Random;

/**
 * Classe utilitaire qui gère les animations de la roulette
 */
public class RouletteAnimationHelper {
    private static final String TAG = "RouletteAnimationHelper";
    private static final int ANIMATION_CYCLES = 5; // Nombre de cycles complets avant de ralentir
    private static final int ANIMATION_DURATION = 8000; // Durée totale de l'animation en ms
    private static final int ANIMATION_STAGE_1_DURATION = 2000; // Durée de la phase rapide
    private static final float DECELERATION_FACTOR = 5.5f; // Plus élevé = arrêt plus abrupt

    private HorizontalScrollView horizontalScrollView;
    private List<BarData> barDataList;
    private List<View> barViews;
    private int cardWidth;
    private Handler handler;
    private OnAnimationCompleteListener listener;
    private Random random;
    private boolean isAnimating = false;
    private int selectedBarIndex = -1;

    /**
     * Interface pour notifier la fin de l'animation
     */
    public interface OnAnimationCompleteListener {
        void onAnimationComplete(int barIndex);

        void onHighlightBar(int barIndex);
    }

    public RouletteAnimationHelper(HorizontalScrollView scrollView, List<BarData> barDataList,
            List<View> barViews, int cardWidth, Handler handler,
            OnAnimationCompleteListener listener) {
        this.horizontalScrollView = scrollView;
        this.barDataList = barDataList;
        this.barViews = barViews;
        this.cardWidth = cardWidth;
        this.handler = handler;
        this.listener = listener;
        this.random = new Random();
    }

    /**
     * Démarre l'animation de la roulette
     */
    public boolean startRouletteAnimation() {
        // Empêcher les animations multiples
        if (isAnimating || barDataList.isEmpty())
            return false;

        isAnimating = true;

        // Réinitialiser les surlignages précédents
        resetCardHighlights();

        // Calculer les paramètres d'animation
        RouletteAnimationParameters params = calculateAnimationParameters();

        // Sélectionner un bar aléatoirement
        int randomBarIndex = random.nextInt(barDataList.size());

        // Configurer les positions
        configureAnimationPositions(params, randomBarIndex);

        // Créer et démarrer les animations
        startTwoPhaseAnimation(params);

        return true;
    }

    /**
     * Calcule les paramètres de base pour l'animation
     */
    private RouletteAnimationParameters calculateAnimationParameters() {
        RouletteAnimationParameters params = new RouletteAnimationParameters();

        params.density = horizontalScrollView.getResources().getDisplayMetrics().density;
        params.cardMargins = (int) (16 * params.density);
        params.cardWidthPixels = (int) (cardWidth * params.density);
        params.totalCardWidth = params.cardWidthPixels + params.cardMargins;
        params.screenWidth = horizontalScrollView.getResources().getDisplayMetrics().widthPixels;

        return params;
    }

    /**
     * Configure les positions pour l'animation
     */
    private void configureAnimationPositions(RouletteAnimationParameters params, int randomBarIndex) {
        // Nombre de répétitions avant que le bar choisi apparaisse
        int repetitions = 3;

        // Calculer la position cible
        params.targetBarPosition = (repetitions * barDataList.size() + randomBarIndex) * params.totalCardWidth;

        // Calculer le décalage pour centrer le bar sous la flèche
        params.middleOffset = (params.screenWidth / 2) - (params.totalCardWidth / 2);

        // Position finale de défilement
        params.finalScrollPosition = params.targetBarPosition - params.middleOffset;

        // Mémoriser l'index
        selectedBarIndex = repetitions * barDataList.size() + randomBarIndex;

        // S'assurer que l'index est valide
        if (selectedBarIndex >= barViews.size()) {
            selectedBarIndex = (barViews.size() / 2) + (randomBarIndex % barDataList.size());
        }
    }

    /**
     * Démarre l'animation en deux phases
     */
    private void startTwoPhaseAnimation(RouletteAnimationParameters params) {
        // Phase 1: Défilement rapide et constant
        ValueAnimator fastAnimator = ValueAnimator.ofInt(0,
                barDataList.size() * params.totalCardWidth * ANIMATION_CYCLES);
        fastAnimator.setDuration(ANIMATION_STAGE_1_DURATION);
        fastAnimator.setInterpolator(new AccelerateDecelerateInterpolator());

        // Phase 2: Ralentissement progressif
        ValueAnimator slowAnimator = ValueAnimator.ofInt(0, params.finalScrollPosition);
        slowAnimator.setDuration(ANIMATION_DURATION - ANIMATION_STAGE_1_DURATION);
        slowAnimator.setInterpolator(new DecelerateInterpolator(DECELERATION_FACTOR));

        // Configurer les écouteurs
        configureFastAnimatorListener(fastAnimator, slowAnimator, params);
        configureSlowAnimatorListener(slowAnimator, params);

        // Démarrer la première phase
        fastAnimator.start();
    }

    /**
     * Configure l'écouteur pour l'animation rapide
     */
    private void configureFastAnimatorListener(ValueAnimator fastAnimator, ValueAnimator slowAnimator,
            RouletteAnimationParameters params) {
        // Écouteur pour les mises à jour
        fastAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            horizontalScrollView.scrollTo(value % (barDataList.size() * params.totalCardWidth), 0);
        });

        // Écouteur pour la fin de l'animation
        fastAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Position de départ pour la phase lente
                int startPosition = Math.max(0,
                        params.finalScrollPosition - (barDataList.size() * params.totalCardWidth));
                horizontalScrollView.scrollTo(startPosition, 0);

                // Démarrer la phase de ralentissement
                slowAnimator.start();
            }
        });
    }

    /**
     * Configure l'écouteur pour l'animation lente
     */
    private void configureSlowAnimatorListener(ValueAnimator slowAnimator, RouletteAnimationParameters params) {
        // Écouteur pour les mises à jour
        slowAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            horizontalScrollView.scrollTo(value, 0);
        });

        // Écouteur pour la fin de l'animation
        slowAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Mettre en évidence le bar sélectionné
                if (listener != null) {
                    listener.onHighlightBar(selectedBarIndex);
                }

                // Délai pour stabilisation
                handler.postDelayed(() -> finalizeAnimation(params), 100);
            }
        });
    }

    /**
     * Finalise l'animation et notifie le résultat
     */
    private void finalizeAnimation(RouletteAnimationParameters params) {
        // Déterminer quel bar est visible au centre
        int currentScrollX = horizontalScrollView.getScrollX();
        int centerX = currentScrollX + (params.screenWidth / 2);
        int barIndexAtCenter = centerX / params.totalCardWidth;
        int originalBarIndex = barIndexAtCenter % barDataList.size();

        // Log pour débogage
        Log.d(TAG, "Animation terminée - Bar sélectionné: " + originalBarIndex);

        // Terminer l'animation
        isAnimating = false;

        // Notifier le listener
        if (listener != null) {
            listener.onAnimationComplete(originalBarIndex);
        }
    }

    /**
     * Réinitialise les surlignages des cartes
     */
    private void resetCardHighlights() {
        for (View barView : barViews) {
            View cardContent = barView.findViewById(android.R.id.content);
            if (cardContent != null) {
                cardContent.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start();
            }
        }
    }

    /**
     * Vérifie si une animation est en cours
     */
    public boolean isAnimating() {
        return isAnimating;
    }
}