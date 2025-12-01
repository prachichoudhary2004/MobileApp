package com.example.worldcurrencyinfo;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private EditText etCountry;
    private Button btnShow;
    private ImageView ivFlag;
    private TextView tvCountryName;
    private TextView tvCurrencyInfo;
    private ImageView ivLocalNote;
    private ImageView ivLocalCoin;

    private final OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etCountry = findViewById(R.id.etCountry);
        btnShow = findViewById(R.id.btnShow);
        ivFlag = findViewById(R.id.ivFlag);
        tvCountryName = findViewById(R.id.tvCountryName);
        tvCurrencyInfo = findViewById(R.id.tvCurrencyInfo);
        ivLocalNote = findViewById(R.id.ivLocalNote);
        ivLocalCoin = findViewById(R.id.ivLocalCoin);

        btnShow.setOnClickListener(v -> {
            String input = etCountry.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter a country name", Toast.LENGTH_SHORT).show();
                return;
            }
            fetchAndDisplayCountry(input);
        });
    }

    private void fetchAndDisplayCountry(String query) {
        // Reset UI
        tvCountryName.setText("");
        tvCurrencyInfo.setText("");
        ivFlag.setImageDrawable(null);
        ivFlag.setVisibility(View.GONE);
        ivLocalNote.setVisibility(View.GONE);
        ivLocalCoin.setVisibility(View.GONE);

        HttpUrl url = new HttpUrl.Builder()
                .scheme("https")
                .host("restcountries.com")
                .addPathSegment("v3.1")
                .addPathSegment("name")
                .addPathSegment(query) // auto-encodes spaces etc.
                .build();

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "WorldCurrencyInfo/1.0 (Android)")
                .get()
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "Network error. Check your internet connection.", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "No results found", Toast.LENGTH_SHORT).show());
                    response.close();
                    return;
                }
                String body = response.body() != null ? response.body().string() : "";
                response.close();

                try {
                    JSONArray arr = new JSONArray(body);
                    if (arr.length() == 0) {
                        runOnUiThread(() ->
                                Toast.makeText(MainActivity.this, "No results found", Toast.LENGTH_SHORT).show());
                        return;
                    }
                    JSONObject first = arr.getJSONObject(0);

                    String officialName = first.optJSONObject("name") != null
                            ? first.getJSONObject("name").optString("official", "")
                            : "";

                    String currencyName = "";
                    String currencySymbol = "";
                    if (first.has("currencies")) {
                        JSONObject currencies = first.getJSONObject("currencies");
                        Iterator<String> keys = currencies.keys();
                        if (keys.hasNext()) {
                            String code = keys.next();
                            JSONObject currency = currencies.getJSONObject(code);
                            currencyName = currency.optString("name", "");
                            currencySymbol = currency.optString("symbol", "");
                        }
                    }

                    String flagUrl = "";
                    if (first.has("flags")) {
                        JSONObject flags = first.getJSONObject("flags");
                        flagUrl = flags.optString("png", "");
                        if (flagUrl.isEmpty()) {
                            flagUrl = flags.optString("svg", "");
                        }
                    }

                    final String fOfficialName = officialName;
                    final String fCurrencyName = currencyName;
                    final String fCurrencySymbol = currencySymbol;
                    final String fFlagUrl = flagUrl;

                    runOnUiThread(() -> {
                        if (fOfficialName.isEmpty()) {
                            Toast.makeText(MainActivity.this, "No results found", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        tvCountryName.setText(fOfficialName);

                        String currencyLine;
                        if (!fCurrencyName.isEmpty() || !fCurrencySymbol.isEmpty()) {
                            if (!fCurrencyName.isEmpty() && !fCurrencySymbol.isEmpty()) {
                                currencyLine = "Currency: " + fCurrencyName + " (" + fCurrencySymbol + ")";
                            } else if (!fCurrencyName.isEmpty()) {
                                currencyLine = "Currency: " + fCurrencyName;
                            } else {
                                currencyLine = "Currency: " + fCurrencySymbol;
                            }
                        } else {
                            currencyLine = "Currency: Not available";
                        }
                        tvCurrencyInfo.setText(currencyLine);

                        if (!fFlagUrl.isEmpty()) {
                            ivFlag.setVisibility(View.VISIBLE);
                            Picasso.get()
                                    .load(fFlagUrl)
                                    .fit()
                                    .centerInside()
                                    .into(ivFlag);
                        }

                        showBonusIfApplicable(fOfficialName);
                    });

                } catch (JSONException e) {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Something went wrong while parsing data.", Toast.LENGTH_SHORT).show());
                }
            }
        });
    }

    private void showBonusIfApplicable(String officialName) {
        String name = officialName.toLowerCase(Locale.US);
        if (name.contains("india")) {
            ivLocalNote.setImageResource(R.drawable.india_note);
            ivLocalCoin.setImageResource(R.drawable.india_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);
        } else if (name.contains("united states") || name.contains("united states of america") || name.contains("usa")) {
            ivLocalNote.setImageResource(R.drawable.usa_note);
            ivLocalCoin.setImageResource(R.drawable.usa_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);
        } else if (name.contains("japan")) {
            ivLocalNote.setImageResource(R.drawable.japan_note);
            ivLocalCoin.setImageResource(R.drawable.japan_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);
        }
        else if (name.contains("australia")) {
            ivLocalNote.setImageResource(R.drawable.australia_note);
            ivLocalCoin.setImageResource(R.drawable.australia_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("brazil")) {
            ivLocalNote.setImageResource(R.drawable.brazil_note);
            ivLocalCoin.setImageResource(R.drawable.brazil_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("canada")) {
            ivLocalNote.setImageResource(R.drawable.canada_note);
            ivLocalCoin.setImageResource(R.drawable.canada_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("china")) {
            ivLocalNote.setImageResource(R.drawable.china_note);
            ivLocalCoin.setImageResource(R.drawable.china_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("egypt")) {
            ivLocalNote.setImageResource(R.drawable.egypt_note);
            ivLocalCoin.setImageResource(R.drawable.egypt_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("france")) {
            ivLocalNote.setImageResource(R.drawable.france_note);
            ivLocalCoin.setImageResource(R.drawable.france_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("germany")) {
            ivLocalNote.setImageResource(R.drawable.germany_note);
            ivLocalCoin.setImageResource(R.drawable.germany_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("indonesia")) {
            ivLocalNote.setImageResource(R.drawable.indonesia_note);
            ivLocalCoin.setImageResource(R.drawable.indonesia_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("italy")) {
            ivLocalNote.setImageResource(R.drawable.italy_note);
            ivLocalCoin.setImageResource(R.drawable.italy_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("mexico")) {
            ivLocalNote.setImageResource(R.drawable.mexico_note);
            ivLocalCoin.setImageResource(R.drawable.mexico_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);


        } else if (name.contains("russia")) {
            ivLocalNote.setImageResource(R.drawable.russia_note);
            ivLocalCoin.setImageResource(R.drawable.russia_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("saudi") || name.contains("saudi_arabia")) {
            ivLocalNote.setImageResource(R.drawable.saudi_arabia_note);
            ivLocalCoin.setImageResource(R.drawable.saudi_arabia_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        }  else if (name.contains("south africa") || name.contains("south_africa")) {
            ivLocalNote.setImageResource(R.drawable.south_africa_note);
            ivLocalCoin.setImageResource(R.drawable.south_africa_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("south korea") || name.contains("south_korea") ||
                name.contains("korea")) {
            ivLocalNote.setImageResource(R.drawable.south_korea_note);
            ivLocalCoin.setImageResource(R.drawable.south_korea_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("spain")) {
            ivLocalNote.setImageResource(R.drawable.spain_note);
            ivLocalCoin.setImageResource(R.drawable.spain_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        }  else if (name.contains("turkey")) {
            ivLocalNote.setImageResource(R.drawable.turkey_note);
            ivLocalCoin.setImageResource(R.drawable.turkey_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("uae")) {
            ivLocalNote.setImageResource(R.drawable.uae_note);
            ivLocalCoin.setImageResource(R.drawable.uae_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);

        } else if (name.contains("uk") || name.contains("united kingdom")
                || name.contains("britain")) {
            ivLocalNote.setImageResource(R.drawable.uk_note);
            ivLocalCoin.setImageResource(R.drawable.uk_coin);
            ivLocalNote.setVisibility(View.VISIBLE);
            ivLocalCoin.setVisibility(View.VISIBLE);
        }


    }
}