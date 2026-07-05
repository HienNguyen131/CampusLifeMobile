package com.example.campuslife.entity.preparation;

import java.util.List;

public class RequestTaskCompletionRequest {
    private List<String> proofUrls;

    public RequestTaskCompletionRequest(List<String> proofUrls) {
        this.proofUrls = proofUrls;
    }

    public List<String> getProofUrls() {
        return proofUrls;
    }

    public void setProofUrls(List<String> proofUrls) {
        this.proofUrls = proofUrls;
    }
}
