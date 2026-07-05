package com.example.campuslife.api;

import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.ActivityBudgetDetailDto;
import com.example.campuslife.entity.preparation.AdminDecisionAllocationAdjustmentRequest;
import com.example.campuslife.entity.preparation.AllocationAdjustmentRequestDto;
import com.example.campuslife.entity.preparation.AllocationAdjustmentSourcePlanItemDto;
import com.example.campuslife.entity.preparation.ApproveExpenseRequest;
import com.example.campuslife.entity.preparation.CreateExpenseRequest;
import com.example.campuslife.entity.preparation.CreateFundAdvanceRequest;
import com.example.campuslife.entity.preparation.ExpenseCategorySuggestionDto;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.FundAdvanceDebtDto;
import com.example.campuslife.entity.preparation.FundAdvanceSourceSuggestionDto;
import com.example.campuslife.entity.preparation.UploadResultDto;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PreparationFinanceApi {
    @GET("/api/preparation/activities/{activityId}/budget")
    Call<ApiResponse<ActivityBudgetDetailDto>> getActivityBudget(
            @Path("activityId") long activityId
    );

    @GET("api/preparation/activities/{activityId}/expenses")
    Call<ApiResponse<List<ExpenseDto>>> listExpenses(
            @Path("activityId") long activityId,
            @Query("status") String status
    );

    @PUT("/api/preparation/expenses/{expenseId}/leader-decision")
    Call<ApiResponse<ExpenseDto>> leaderDecision(
            @Path("expenseId") Long expenseId,
            @Body ApproveExpenseRequest request
    );

    @PUT("/api/preparation/expenses/{expenseId}/admin-decision")
    Call<ApiResponse<ExpenseDto>> adminDecision(
            @Path("expenseId") Long expenseId,
            @Body ApproveExpenseRequest request
    );

    @GET("/api/preparation/tasks/{taskId}/fund-advances")
    Call<ApiResponse<List<AdvanceHistoryDto>>> getFundAdvances(
            @Path("taskId") Long taskId
    );

    @GET("api/preparation/tasks/{taskId}/fund-advance-source-suggestions")
    Call<ApiResponse<List<FundAdvanceSourceSuggestionDto>>> suggestFundAdvanceSources(
            @Path("taskId") Long taskId,
            @Query("amount") String amount
    );

    @GET("/api/preparation/tasks/{taskId}/expense-category-suggestions")
    Call<ApiResponse<List<ExpenseCategorySuggestionDto>>> getExpenseCategorySuggestions(
            @Path("taskId") Long taskId,
            @Query("amount") String amount
    );

    @POST("api/preparation/tasks/{taskId}/fund-advances")
    Call<ApiResponse<AdvanceHistoryDto>> createFundAdvance(
            @Path("taskId") Long taskId,
            @Body CreateFundAdvanceRequest request
    );

    @GET("api/preparation/my/fund-advances")
    Call<ApiResponse<List<AdvanceHistoryDto>>> listMyFundAdvances(
            @Query("activityId") Long activityId,
            @Query("taskId") Long taskId
    );

    @PUT("/api/preparation/fund-advances/{fundAdvanceId}/admin-decision")
    Call<ApiResponse<AdvanceHistoryDto>> adminDecideFundAdvance(
            @Path("fundAdvanceId") Long fundAdvanceId,
            @Body ApproveExpenseRequest request
    );

    @PUT("/api/preparation/fund-advances/{fundAdvanceId}/return")
    Call<ApiResponse<AdvanceHistoryDto>> returnFundAdvance(
            @Path("fundAdvanceId") Long fundAdvanceId
    );

    @GET("/api/preparation/activities/{activityId}/fund-advance-debts")
    Call<ApiResponse<List<FundAdvanceDebtDto>>> getFundAdvanceDebts(
            @Path("activityId") Long activityId,
            @Query("studentId") Long studentId
    );

    @GET("/api/preparation/activities/{activityId}/allocation-adjustments")
    Call<ApiResponse<List<AllocationAdjustmentRequestDto>>> listAllocationAdjustmentRequests(
            @Path("activityId") Long activityId,
            @Query("status") String status
    );

    @GET("/api/preparation/allocation-adjustments/{requestId}/source-plan")
    Call<ApiResponse<List<AllocationAdjustmentSourcePlanItemDto>>> getAllocationAdjustmentSourcePlan(
            @Path("requestId") Long requestId
    );

    @PUT("/api/preparation/allocation-adjustments/{requestId}/admin-decision")
    Call<ApiResponse<AllocationAdjustmentRequestDto>> adminDecideAllocationAdjustment(
            @Path("requestId") Long requestId,
            @Body AdminDecisionAllocationAdjustmentRequest request
    );

    @POST("/api/preparation/tasks/{taskId}/expenses")
    Call<ApiResponse<ExpenseDto>> createExpense(
            @Path("taskId") Long taskId,
            @Body CreateExpenseRequest request
    );

    @Multipart
    @POST("/api/preparation/tasks/{taskId}/expenses/evidence")
    Call<ApiResponse<UploadResultDto>> uploadExpenseEvidence(
            @Path("taskId") Long taskId,
            @Part MultipartBody.Part file
    );
}
