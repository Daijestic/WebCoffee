package com.javaweb.controller;

import com.javaweb.dto.reponse.ProductResponse;
import com.javaweb.dto.request.ProductRequest;
import com.javaweb.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @GetMapping("/{productId}")
    @ResponseBody
    public ProductResponse getProduct(@PathVariable Long productId) {
        return productService.getProductById(productId);
    }

    @PostMapping("/add")
    @ResponseBody
    public ResponseEntity<?> addProduct(@ModelAttribute ProductRequest productRequest,
                                        @RequestParam(value = "productImage", required = false) MultipartFile productImage)
            throws IOException {
        try {
            ProductResponse savedProduct = productService.save(productRequest, productImage);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Thêm sản phẩm thành công!");
            response.put("product", savedProduct);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi thêm sản phẩm: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PutMapping("/update")
    @ResponseBody
    public ResponseEntity<?> updateProduct(@ModelAttribute ProductRequest productRequest,
                                           @RequestParam(value = "productImage", required = false) MultipartFile productImage)
            throws IOException {
        try {
            ProductResponse updatedProduct = productService.update(productRequest, productImage);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Cập nhật sản phẩm thành công!");
            response.put("product", updatedProduct);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi cập nhật sản phẩm: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @DeleteMapping("/delete/{deleteProductId}")
    @ResponseBody
    public ResponseEntity<?> deleteProduct(@PathVariable Long deleteProductId) {
        try {
            productService.delete(deleteProductId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Xóa sản phẩm thành công!");

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "Lỗi khi xóa sản phẩm: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

}