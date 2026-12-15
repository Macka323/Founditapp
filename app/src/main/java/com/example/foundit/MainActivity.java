package com.example.foundit;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_MAP_ITEM_ID = "extra_open_map_item_id";

    private static final String STATE_SELECTED_NAV_ID = "selected_nav_id";
    private static final String STATE_SHOWING_MAP = "showing_map";

    private BottomNavigationView bottomNav;
    private Toolbar toolbar;
    private int currentNavItemId = R.id.nav_home;
    private boolean showingMap = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        toolbar = findViewById(R.id.my_toolbar);
        setSupportActionBar(toolbar);

        bottomNav = findViewById(R.id.bottom_navigation);

        if (savedInstanceState != null) {
            currentNavItemId = savedInstanceState.getInt(STATE_SELECTED_NAV_ID, R.id.nav_home);
            showingMap = savedInstanceState.getBoolean(STATE_SHOWING_MAP, false);
        }

        if (showingMap) {
            toolbar.setTitle(R.string.nav_title_map);
        } else {
            updateToolbarTitle(currentNavItemId);
        }
        bottomNav.setSelectedItemId(currentNavItemId);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStackImmediate(
                        null,
                        FragmentManager.POP_BACK_STACK_INCLUSIVE
                );
            }
            if (itemId == currentNavItemId && !showingMap) {
                updateToolbarTitle(itemId);
                return true;
            }
            Fragment target = createFragmentForNavId(itemId);
            if (target == null) {
                return false;
            }
            currentNavItemId = itemId;
            showingMap = false;
            replaceFragment(target);
            updateToolbarTitle(itemId);
            invalidateOptionsMenu();
            return true;
        });

        bottomNav.setOnItemReselectedListener(item -> {
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStackImmediate(
                        null,
                        FragmentManager.POP_BACK_STACK_INCLUSIVE
                );
                updateToolbarTitle(currentNavItemId);
            }
            if (showingMap) {
                Fragment target = createFragmentForNavId(item.getItemId());
                if (target != null) {
                    showingMap = false;
                    replaceFragment(target);
                    updateToolbarTitle(item.getItemId());
                    invalidateOptionsMenu();
                }
            }
        });

        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            if (getSupportFragmentManager().getBackStackEntryCount() == 0 && !showingMap) {
                updateToolbarTitle(currentNavItemId);
            }
        });

        if (savedInstanceState == null && getIntent() != null && getIntent().hasExtra(EXTRA_OPEN_MAP_ITEM_ID)) {
            openMapFragment(getIntent().getStringExtra(EXTRA_OPEN_MAP_ITEM_ID));
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.hasExtra(EXTRA_OPEN_MAP_ITEM_ID)) {
            openMapFragment(intent.getStringExtra(EXTRA_OPEN_MAP_ITEM_ID));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_map_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem mapItem = menu.findItem(R.id.action_open_map);
        if (mapItem != null) {
            mapItem.setVisible(!showingMap);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_open_map) {
            openMapFragment(null);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_NAV_ID, currentNavItemId);
        outState.putBoolean(STATE_SHOWING_MAP, showingMap);
    }

    public void openMapFragment(@Nullable String focusItemId) {
        showingMap = true;
        replaceFragment(MapsFragment.newInstance(focusItemId));
        if (toolbar != null) {
            toolbar.setTitle(R.string.nav_title_map);
        }
        invalidateOptionsMenu();
    }

    /**
     * Navigates to the given fragment and keeps the bottom navigation bar and toolbar title
     * synchronized when the destination corresponds to a top-level tab.
     */
    public void navigateToFragment(Fragment fragment) {
        if (fragment instanceof MapsFragment) {
            showingMap = true;
            replaceFragment(fragment);
            if (toolbar != null) {
                toolbar.setTitle(R.string.nav_title_map);
            }
            invalidateOptionsMenu();
            return;
        }
        int targetNavId = getNavIdForFragment(fragment);
        if (targetNavId != 0 && bottomNav != null) {
            if (targetNavId == currentNavItemId && showingMap) {
                showingMap = false;
                replaceFragment(fragment);
                updateToolbarTitle(targetNavId);
                invalidateOptionsMenu();
            } else {
                bottomNav.setSelectedItemId(targetNavId);
            }
        } else {
            showingMap = false;
            getSupportFragmentManager()
                    .beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.fragment_main_act, fragment)
                    .addToBackStack(null)
                    .commit();
            if (toolbar != null && fragment instanceof MyItemsFragment) {
                toolbar.setTitle(getString(R.string.nav_title_my_items));
            }
            invalidateOptionsMenu();
        }
    }

    private Fragment createFragmentForNavId(int itemId) {
        if (itemId == R.id.nav_home) {
            return new HomeFragment();
        } else if (itemId == R.id.nav_found) {
            return new FoundItemsFragment();
        } else if (itemId == R.id.nav_lost) {
            return new LostItemFragment();
        } else if (itemId == R.id.nav_search) {
            return new SearchFragment();
        } else if (itemId == R.id.nav_profile) {
            return new MyProfileFragment();
        }
        return null;
    }

    private int getNavIdForFragment(Fragment fragment) {
        if (fragment instanceof HomeFragment) {
            return R.id.nav_home;
        } else if (fragment instanceof FoundItemsFragment) {
            return R.id.nav_found;
        } else if (fragment instanceof LostItemFragment) {
            return R.id.nav_lost;
        } else if (fragment instanceof SearchFragment) {
            return R.id.nav_search;
        } else if (fragment instanceof MyProfileFragment) {
            return R.id.nav_profile;
        }
        return 0;
    }

    private void updateToolbarTitle(int itemId) {
        if (toolbar == null) {
            return;
        }
        int titleRes;
        if (itemId == R.id.nav_found) {
            titleRes = R.string.nav_title_found;
        } else if (itemId == R.id.nav_lost) {
            titleRes = R.string.nav_title_lost;
        } else if (itemId == R.id.nav_search) {
            titleRes = R.string.nav_title_search;
        } else if (itemId == R.id.nav_profile) {
            titleRes = R.string.nav_title_profile;
        } else {
            titleRes = R.string.app_name;
        }
        toolbar.setTitle(getString(titleRes));
    }

    private void replaceFragment(Fragment fragment) {
        FragmentTransaction transaction = getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragment_main_act, fragment);
        transaction.commit();
    }
}
