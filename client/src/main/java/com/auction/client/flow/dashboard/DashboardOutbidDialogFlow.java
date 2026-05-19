package com.auction.client.flow.dashboard;

import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;

public class DashboardOutbidDialogFlow {

    public OutbidDialogSubmissionResult handleSubmission(String newMaxAmountInput, Long auctionId) {
        if (newMaxAmountInput == null || newMaxAmountInput.trim().isEmpty()) {
            return OutbidDialogSubmissionResult.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
        }
        try {
            double newMaxAmount = Double.parseDouble(newMaxAmountInput.trim());
            if (newMaxAmount <= 0) {
                return OutbidDialogSubmissionResult.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
            }
            return OutbidDialogSubmissionResult.request(auctionId, newMaxAmount);
        } catch (NumberFormatException e) {
            return OutbidDialogSubmissionResult.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
        }
    }

    public OutbidDialogServerResult handleServerResponse(Object response, double submittedMaxAmount) {
        if (response instanceof SuccessResponse) {
            return OutbidDialogServerResult.success(submittedMaxAmount);
        }
        if (response instanceof ErrorResponse error) {
            return OutbidDialogServerResult.error("Bật Auto-bid thất bại: " + error.message());
        }
        return OutbidDialogServerResult.error("Bật Auto-bid thất bại.");
    }

    public OutbidDialogServerResult handleServerResponse(Object response) {
        return handleServerResponse(response, 0);
    }
}
