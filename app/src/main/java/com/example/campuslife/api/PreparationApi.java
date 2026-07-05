package com.example.campuslife.api;

import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.PreparationTaskMemberDto;
import com.example.campuslife.entity.TaskStatsRespone;
import com.example.campuslife.entity.preparation.CreateExpenseRequest;
import com.example.campuslife.entity.preparation.CreatePreparationTaskRequest;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.OrganizerDto;
import com.example.campuslife.entity.preparation.AllocateTaskFromCategoryRequest;
import com.example.campuslife.entity.preparation.ApproveTaskCompletionRequest;
import com.example.campuslife.entity.preparation.PreparationDashboardDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.example.campuslife.entity.preparation.RequestTaskCompletionRequest;
import com.example.campuslife.entity.preparation.TaskAllocationSourceDto;
import com.example.campuslife.entity.preparation.UpdateTaskStatusRequest;
import com.example.campuslife.entity.preparation.UploadResultDto;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PreparationApi {
    @GET("/api/preparation/my/activity-ids")
    Call<ApiResponse<List<Long>>> myPreparationActivityIds();

    @GET("/api/preparation/activities/{activityId}/dashboard")
    Call<ApiResponse<PreparationDashboardDto>> getDashboard(@Path("activityId") long activityId);

    @GET("/api/preparation/activities/{activityId}/organizers")
    Call<ApiResponse<List<OrganizerDto>>> listOrganizers(
            @Path("activityId") long activityId
    );

    @POST("/api/preparation/activities/{activityId}/tasks")
    Call<ApiResponse<PreparationTaskDto>> createTask(
            @Path("activityId") long activityId,
            @Body CreatePreparationTaskRequest request
    );

    @PUT("/api/preparation/tasks/{taskId}/accept")
    Call<ApiResponse<PreparationTaskDto>> acceptTask(
            @Path("taskId") Long taskId
    );

    @PUT("/api/preparation/tasks/{taskId}/request-complete")
    Call<ApiResponse<PreparationTaskDto>> requestCompleteTask(
            @Path("taskId") Long taskId,
            @Body RequestTaskCompletionRequest request
    );

    @PUT("/api/preparation/tasks/{taskId}/complete-decision")
    Call<ApiResponse<PreparationTaskDto>> completeDecision(
            @Path("taskId") Long taskId,
            @Body ApproveTaskCompletionRequest request
    );

    @PUT("/api/preparation/activities/{activityId}/organizers/{studentId}/prep-supervisor")
    Call<ApiResponse<Object>> grantPrepSupervisor(
            @Path("activityId") Long activityId,
            @Path("studentId") Long studentId
    );

    @DELETE("/api/preparation/activities/{activityId}/organizers/{studentId}/prep-supervisor")
    Call<ApiResponse<Object>> revokePrepSupervisor(
            @Path("activityId") Long activityId,
            @Path("studentId") Long studentId
    );

    @Multipart
    @POST("/api/preparation/tasks/{taskId}/completion-proofs")
    Call<ResponseBody> uploadCompletionProof(
            @Path("taskId") Long taskId,
            @Part MultipartBody.Part file
    );

    @GET("/api/preparation/activities/{activityId}/expenses")
    Call<ApiResponse<List<ExpenseDto>>> listExpenses(
            @Path("activityId") long activityId,
            @Query("status") String status);

    @Multipart
    @POST("/api/preparation/activities/{activityId}/expenses/evidence")
    Call<ApiResponse<UploadResultDto>> uploadEvidence(
            @Path("activityId") long activityId,
            @Part MultipartBody.Part file);

    @POST("/api/preparation/activities/{activityId}/expenses")
    Call<ApiResponse<ExpenseDto>> createExpense(
            @Path("activityId") long activityId,
            @Body CreateExpenseRequest body);

    @GET("api/preparation/stats/{id}")
    Call<TaskStatsRespone> getStats(@Path("id") long id);
    @GET("api/preparation/my/activities/tasks")
    Call<ApiResponse<List<PreparationTaskDto>>> getMyTasks(
            @Query("activityId") Long activityId
    );
    @GET("api/preparation/detail/{id}")
    Call<ApiResponse<PreparationTaskDto>> detail(@Path("id") Long id);
    @GET("api/preparation/tasks/{taskId}/members")
    Call<ApiResponse<List<PreparationTaskMemberDto>>> listTaskMembers(
            @Path("taskId") Long taskId
    );

    @GET("/api/preparation/tasks/{taskId}/allocation-sources")
    Call<ApiResponse<List<TaskAllocationSourceDto>>> getTaskAllocationSources(
            @Path("taskId") Long taskId
    );

    @PUT("/api/preparation/tasks/{taskId}/allocation")
    Call<ApiResponse<PreparationTaskDto>> allocateTaskFromCategory(
            @Path("taskId") Long taskId,
            @Body AllocateTaskFromCategoryRequest request
    );

    @POST("/api/preparation/tasks/{taskId}/members/{studentId}")
    Call<ApiResponse<Object>> addTaskMember(
            @Path("taskId") Long taskId,
            @Path("studentId") Long studentId
    );

    @DELETE("/api/preparation/tasks/{taskId}/members/{studentId}")
    Call<ApiResponse<Object>> deleteTaskMember(
            @Path("taskId") Long taskId,
            @Path("studentId") Long studentId
    );

    @POST("/api/preparation/tasks/{taskId}/leaders/{studentId}")
    Call<ApiResponse<Object>> assignTaskLeader(
            @Path("taskId") Long taskId,
            @Path("studentId") Long studentId
    );

    @DELETE("/api/preparation/tasks/{taskId}/leaders/{studentId}")
    Call<ApiResponse<Object>> removeTaskLeader(
            @Path("taskId") Long taskId,
            @Path("studentId") Long studentId
    );
}
