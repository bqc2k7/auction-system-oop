package com.auction.client.flow.login;

import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.LoginResponse;

/**
 * Flow class cho màn hình Login.
 *
 * <p>Controller giữ: FXML binding, gọi client.sendRequestWithTimeout(), render error label,
 * mở màn hình Dashboard sau khi đăng nhập thành công.
 *
 * <p>Flow giữ: validate input, map server response → action.
 */
public class LoginFlow {

    /**
     * Validate thông tin đăng nhập trước khi gửi request.
     *
     * @param username username từ text field (đã trim)
     * @param password password từ password field
     * @return kết quả validation
     */
    public LoginValidationResult validateInput(String username, String password) {
        if (username == null || username.isEmpty()) {
            return LoginValidationResult.error("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
        }
        if (password == null || password.isEmpty()) {
            return LoginValidationResult.error("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
        }
        return LoginValidationResult.valid();
    }

    /**
     * Map server response sau khi gửi LoginRequest thành action cụ thể cho controller.
     *
     * @param response object nhận từ server
     * @return action mà controller cần thực hiện
     */
    public LoginResponseAction mapResponse(Object response) {
        if (response instanceof LoginResponse loginResponse) {
            return LoginResponseAction.success(loginResponse.user());
        }
        if (response instanceof ErrorResponse error) {
            return LoginResponseAction.error(error.message());
        }
        return LoginResponseAction.unknown("Phản hồi đăng nhập không hợp lệ!");
    }
}
