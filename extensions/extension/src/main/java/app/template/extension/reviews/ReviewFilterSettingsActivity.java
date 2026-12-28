package app.template.extension.reviews;

import android.os.Bundle;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavGraphNavigator;
import androidx.navigation.fragment.NavHostFragment;
import app.template.extension.settings.SurfaceColors;

/** Native-themed Mods entry point for the same review filter used by review lists. */
public final class ReviewFilterSettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        FrameLayout content = new FrameLayout(this);
        content.setId(android.R.id.custom);
        content.setBackgroundColor(SurfaceColors.background(this));
        // The native fragment layout handles status/navigation bar insets.
        setContentView(content);

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(android.R.id.custom);
        if (host == null) {
            host = new NavHostFragment();
            getSupportFragmentManager().beginTransaction()
                    .replace(android.R.id.custom, host)
                    .setPrimaryNavigationFragment(host)
                    .commitNow();
        }
        NavController controller = host.getNavController();
        NavGraph graph = new NavGraph(new NavGraphNavigator(controller.getNavigatorProvider()));
        graph.setRoute("morphe/review-filter-settings");
        // Register before installing the graph so saved drafts can restore their destination.
        ReviewFilterPage.register(controller, graph);
        graph.setStartDestination(graph.findNode(ReviewFilterPage.ROUTE).getId());
        controller.setGraph(graph);
    }
}
