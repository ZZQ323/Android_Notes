package com.example.bmi_mvi;

import android.os.Bundle;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * MVI Pattern - View Layer (Activity)
 * Renders state and sends intents to the reducer
 */
public class MainActivity extends AppCompatActivity {

    private EditText editHeight;
    private EditText editWeight;
    private EditText editAge;
    private RadioGroup radioGender;
    private View cardAdultResult;
    private View cardChildResult;
    
    private MainState currentState;
    private MainReducer reducer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize views
        editHeight = findViewById(R.id.editHeight);
        editWeight = findViewById(R.id.editWeight);
        editAge = findViewById(R.id.editAge);
        radioGender = findViewById(R.id.radioGender);
        cardAdultResult = findViewById(R.id.cardAdultResult);
        cardChildResult = findViewById(R.id.cardChildResult);

        // Register context menu
        registerForContextMenu(editHeight);
        registerForContextMenu(editWeight);
        registerForContextMenu(editAge);

        // Initialize reducer and state
        reducer = new MainReducer();
        currentState = new MainState.Builder().build();

        // Set up listeners
        setupListeners();
        
        // Initial render
        render(currentState);
    }

    private void setupListeners() {
        // Calculate button
        findViewById(R.id.btnCalculate).setOnClickListener(v -> {
            dispatch(new Intent.CalculateBmi());
        });

        // Radio group for gender
        radioGender.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioMale) {
                dispatch(new Intent.SetGender(Gender.MALE));
            } else if (checkedId == R.id.radioFemale) {
                dispatch(new Intent.SetGender(Gender.FEMALE));
            }
        });
    }

    /**
     * Dispatch an intent to the reducer
     */
    private void dispatch(Intent intent) {
        // Capture current input values before processing
        captureInputValues();
        
        // Reduce to new state
        MainState newState = reducer.reduce(currentState, intent);
        
        // Update state and render
        currentState = newState;
        render(currentState);
    }

    /**
     * Capture current input values and update state
     */
    private void captureInputValues() {
        Double height = parseDouble(editHeight);
        Double weight = parseDouble(editWeight);
        Integer age = parseInt(editAge);

        MainState.Builder builder = new MainState.Builder(currentState);
        
        if (height != null) {
            builder.height(height);
        }
        if (weight != null) {
            builder.weight(weight);
        }
        if (age != null) {
            builder.age(age);
        }
        
        currentState = builder.build();
    }

    /**
     * Render the current state to the UI
     */
    private void render(MainState state) {
        // Show/hide result cards
        cardAdultResult.setVisibility(state.isShowAdultResult() ? View.VISIBLE : View.GONE);
        cardChildResult.setVisibility(state.isShowChildResult() ? View.VISIBLE : View.GONE);

        // Display result if present
        BmiResult result = state.getResult();
        if (result != null) {
            if (result.isChild()) {
                displayChildResult(result, state.getAge(), state.getGender());
            } else {
                displayAdultResult(result);
            }
        }

        // Show error if present
        String error = state.getErrorMessage();
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
        }
    }

    private void displayAdultResult(BmiResult result) {
        TextView textBmi = findViewById(R.id.textAdultBmi);
        TextView textCategory = findViewById(R.id.textAdultCategory);
        TextView textAdvice = findViewById(R.id.textAdultAdvice);
        TextView textWarning = findViewById(R.id.textAdultWarning);

        textBmi.setText(getString(R.string.bmi_value_format, result.getBmi()));
        textCategory.setText(categoryLabel(result.getCategory()));
        textCategory.setTextColor(getColorForCategory(result.getCategory()));
        textAdvice.setText(adviceFor(result.getCategory()));
        applyWarningDesign(cardAdultResult, textWarning, result.getCategory());
    }

    private void displayChildResult(BmiResult result, int age, Gender gender) {
        TextView textSubtitle = findViewById(R.id.textChildSubtitle);
        TextView textBmi = findViewById(R.id.textChildBmi);
        TextView textCategory = findViewById(R.id.textChildCategory);
        TextView textAdvice = findViewById(R.id.textChildAdvice);
        TextView textWarning = findViewById(R.id.textChildWarning);

        if (gender != null) {
            String who = getString(gender == Gender.MALE ? R.string.gender_male : R.string.gender_female);
            textSubtitle.setText(getString(R.string.child_subtitle_format, who, age));
        }

        textBmi.setText(getString(R.string.bmi_value_format, result.getBmi()));
        textCategory.setText(categoryLabel(result.getCategory()));
        textCategory.setTextColor(getColorForCategory(result.getCategory()));
        textAdvice.setText(adviceFor(result.getCategory()));
        applyWarningDesign(cardChildResult, textWarning, result.getCategory());
    }

    private void applyWarningDesign(View card, TextView warningView, WeightCategory category) {
        if (category == WeightCategory.SEVERELY_UNDERWEIGHT) {
            card.setBackgroundResource(R.drawable.bg_warning_underweight);
            warningView.setTextColor(getColor(R.color.warning_text_under));
            warningView.setVisibility(View.VISIBLE);
        } else if (category == WeightCategory.SEVERELY_OVERWEIGHT) {
            card.setBackgroundResource(R.drawable.bg_warning_overweight);
            warningView.setTextColor(getColor(R.color.warning_text));
            warningView.setVisibility(View.VISIBLE);
        } else {
            card.setBackgroundResource(R.drawable.bg_card);
            warningView.setVisibility(View.GONE);
        }
    }

    private String categoryLabel(WeightCategory category) {
        switch (category) {
            case SEVERELY_UNDERWEIGHT: return getString(R.string.cat_severely_underweight);
            case UNDERWEIGHT: return getString(R.string.cat_underweight);
            case NORMAL: return getString(R.string.cat_normal);
            case OVERWEIGHT: return getString(R.string.cat_overweight);
            case OBESE: return getString(R.string.cat_obese);
            case SEVERELY_OVERWEIGHT:
            default: return getString(R.string.cat_severely_overweight);
        }
    }

    private int getColorForCategory(WeightCategory category) {
        switch (category) {
            case SEVERELY_UNDERWEIGHT: return getColor(R.color.status_severe_underweight);
            case UNDERWEIGHT: return getColor(R.color.status_underweight);
            case NORMAL: return getColor(R.color.status_normal);
            case OVERWEIGHT: return getColor(R.color.status_overweight);
            case OBESE: return getColor(R.color.status_obese);
            case SEVERELY_OVERWEIGHT:
            default: return getColor(R.color.status_severe_overweight);
        }
    }

    private String adviceFor(WeightCategory category) {
        switch (category) {
            case SEVERELY_UNDERWEIGHT: return getString(R.string.advice_severely_underweight);
            case UNDERWEIGHT: return getString(R.string.advice_underweight);
            case NORMAL: return getString(R.string.advice_normal);
            case OVERWEIGHT: return getString(R.string.advice_overweight);
            case OBESE: return getString(R.string.advice_obese);
            case SEVERELY_OVERWEIGHT:
            default: return getString(R.string.advice_severely_overweight);
        }
    }

    // Options Menu
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_reset) {
            dispatch(new Intent.Reset());
            editHeight.setText("");
            editWeight.setText("");
            editAge.setText("");
            radioGender.clearCheck();
            return true;
        } else if (id == R.id.menu_about) {
            showAboutDialog();
            return true;
        } else if (id == R.id.menu_help) {
            showHelpDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // Context Menu
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        getMenuInflater().inflate(R.menu.menu_context, menu);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int id = item.getItemId();
        EditText target = getTargetEditText();
        if (target == null) return false;

        if (id == R.id.context_clear) {
            target.setText("");
            return true;
        } else if (id == R.id.context_paste) {
            android.content.ClipboardManager clipboard = 
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clipboard.hasPrimaryClip()) {
                android.content.ClipData.Item clipItem = clipboard.getPrimaryClip().getItemAt(0);
                target.setText(clipItem.getText());
            }
            return true;
        }
        return super.onContextItemSelected(item);
    }

    private EditText getTargetEditText() {
        View focused = getCurrentFocus();
        if (focused instanceof EditText) {
            return (EditText) focused;
        }
        return null;
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
            .setTitle(R.string.about_title)
            .setMessage(R.string.about_message)
            .setPositiveButton(android.R.string.ok, null)
            .show();
    }

    private void showHelpDialog() {
        String helpText = getString(R.string.ref_adult_body) + "\n\n" + getString(R.string.ref_child_body);
        new AlertDialog.Builder(this)
            .setTitle(R.string.menu_help)
            .setMessage(helpText)
            .setPositiveButton(android.R.string.ok, null)
            .show();
    }

    private static Double parseDouble(EditText field) {
        try {
            return Double.parseDouble(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(EditText field) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
