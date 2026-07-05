package com.example.campuslife.activity;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campuslife.R;
import com.example.campuslife.adapter.ChatAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.entity.chat.ChatMessage;
import com.example.campuslife.entity.chat.ChatbotActivityOptionResponse;
import com.example.campuslife.entity.chat.ChatbotMessageRequest;
import com.example.campuslife.entity.chat.ChatbotMessageResponse;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends AppCompatActivity {
    private RecyclerView rvChat;
    private EditText edtMessage;
    private ImageView btnSend, btnBack;
    private LinearLayout layoutSuggestions;
    private View emptyStateContainer;
    private ChatAdapter chatAdapter;
    private Long conversationId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        rvChat = findViewById(R.id.rvChat);
        edtMessage = findViewById(R.id.edtMessage);
        btnSend = findViewById(R.id.btnSend);
        btnBack = findViewById(R.id.btnBack);
        layoutSuggestions = findViewById(R.id.layoutSuggestions);
        emptyStateContainer = findViewById(R.id.emptyStateContainer);

        btnBack.setOnClickListener(v -> finish());

        chatAdapter = new ChatAdapter(this::handleOptionClick);
        rvChat.setAdapter(chatAdapter);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                updateEmptyState();
            }

            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                updateEmptyState();
            }

            @Override
            public void onItemRangeRemoved(int positionStart, int itemCount) {
                updateEmptyState();
            }
        });

        setupSuggestions();
        updateEmptyState();
        btnSend.setOnClickListener(v -> handleSendMessage());
    }

    private void setupSuggestions() {
        layoutSuggestions.removeAllViews();

        String[] suggestedQuestions = getResources().getStringArray(R.array.chat_suggested_questions);
        for (String question : suggestedQuestions) {
            TextView chip = new TextView(this);
            chip.setText(question);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            int horizontalPadding = dpToPx(16);
            int verticalPadding = dpToPx(8);
            chip.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding);
            chip.setBackgroundResource(R.drawable.bg_chat_option);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            int horizontalMargin = dpToPx(6);
            params.setMargins(horizontalMargin, 0, horizontalMargin, 0);
            chip.setLayoutParams(params);

            chip.setOnClickListener(v -> {
                edtMessage.setText(question);
                handleSendMessage();
                layoutSuggestions.setVisibility(View.GONE);
            });

            layoutSuggestions.addView(chip);
        }
    }

    private void updateEmptyState() {
        if (emptyStateContainer == null) {
            return;
        }
        emptyStateContainer.setVisibility(chatAdapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void handleOptionClick(ChatbotActivityOptionResponse option) {
        if (option == null || option.getName() == null) {
            return;
        }
        String eventName = option.getName().trim();
        submitUserMessage(eventName, eventName, option.getId());
    }

    private void handleSendMessage() {
        String message = edtMessage.getText().toString().trim();
        if (message.isEmpty()) {
            return;
        }
        edtMessage.setText("");
        submitUserMessage(message, message, null);
    }

    private void submitUserMessage(String displayMessage, String botPayload, Long contextActivityId) {
        if (displayMessage == null || displayMessage.trim().isEmpty()) {
            return;
        }
        if (botPayload == null || botPayload.trim().isEmpty()) {
            return;
        }

        chatAdapter.addMessage(new ChatMessage(displayMessage, ChatMessage.USER));
        rvChat.scrollToPosition(chatAdapter.getItemCount() - 1);
        sendMessageToBot(botPayload, contextActivityId);
    }

    private void sendMessageToBot(String text, Long contextActivityId) {
        ChatbotMessageRequest request = new ChatbotMessageRequest();
        request.setMessage(text);
        request.setConversationId(conversationId);
        request.setContextActivityId(contextActivityId);

        ApiClient.chat(this).sendRequestToChatbot(request).enqueue(new Callback<ChatbotMessageResponse>() {
            @Override
            public void onResponse(Call<ChatbotMessageResponse> call, Response<ChatbotMessageResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(
                            ChatActivity.this,
                            getString(R.string.chat_http_error, response.code(), response.message()),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                ChatbotMessageResponse chatbotResponse = response.body();
                conversationId = chatbotResponse.getConversationId();

                String answer = chatbotResponse.getAnswer() != null
                        ? chatbotResponse.getAnswer()
                        : getString(R.string.chat_no_response);

                chatAdapter.addMessage(new ChatMessage(
                        answer,
                        ChatMessage.BOT,
                        chatbotResponse.getActivityOptions()
                ));
                rvChat.scrollToPosition(chatAdapter.getItemCount() - 1);
            }

            @Override
            public void onFailure(Call<ChatbotMessageResponse> call, Throwable throwable) {
                chatAdapter.addMessage(new ChatMessage(
                        getString(R.string.chat_network_error),
                        ChatMessage.BOT
                ));
                rvChat.scrollToPosition(chatAdapter.getItemCount() - 1);
            }
        });
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
