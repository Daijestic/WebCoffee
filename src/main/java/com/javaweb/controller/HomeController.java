package com.javaweb.controller;


import com.javaweb.dto.reponse.ProductResponse;
import com.javaweb.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.ui.Model;

import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    @Autowired
    private ProductService productService;

    @GetMapping("/muangay")
    public ModelAndView home() {
        ModelAndView modelAndView = new ModelAndView("web/muangay");
        return modelAndView;
    }
    @GetMapping("/index")
    public String index(){
        return "index";
    }
    @GetMapping("/khampha")
    public String khampha(){
        return "web/khampha";
    }

    @GetMapping("/tinhhoatra")
    public String tinhhoatra(Model model){
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Trà");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/tinhhoatra";
    }

    @GetMapping("/quancaphe")
    public String quancaphe() {
        return "web/quancaphe";
    }
    @GetMapping("/menunguyenban")
    public String menunguyenban(Model model) {
        List<ProductResponse> danhSachMon = new ArrayList<>();
        danhSachMon.addAll(productService.findAllByLoaiMon("Freeze"));
        danhSachMon.addAll(productService.findAllByLoaiMon("Cà Phê Phin"));
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/menunguyenban";
    }
    @GetMapping("/thucdonmonan")
    public String thucdon(Model model) {
        List<ProductResponse> danhSachMon = new ArrayList<>();
        danhSachMon.addAll(productService.findAllByLoaiMon("Bánh Ngọt"));
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/thucdonmonan";
    }



    @GetMapping("/dongcaphedacbiet")
    public String dongcaphedacbiet(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Cà phê phin");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/dongcaphedacbiet";
    }
    @GetMapping("/caphe/{id}/{loaiMon}")
    public String chiTietMon(@PathVariable String id,
                             @PathVariable String loaiMon,
                             Model model) {
        ProductResponse mon = (ProductResponse) productService.findByTenMon(id);
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon(loaiMon);

        model.addAttribute("mon", mon);
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/trathachdao";
    }
    @GetMapping("/thucdon")
    public String thucdon(){
        return "web/thucdon";
    }
    @GetMapping("/caphe")
    public String caphe(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Cà phê phin");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/caphe";
    }
    @GetMapping("/caphephin")
    public String caphephin(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Cà phê phin");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/caphephin";
    }
    @GetMapping("/phindi")
    public String phindi(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("PhinDi");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/caphe";
    }
    @GetMapping("/freeze")
    public String freeze(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Freeze");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/freeze";
    }
    @GetMapping("/tra")
    public String tra(Model model) {
        List<ProductResponse> danhSachMon = productService.findAllByLoaiMon("Trà");
        model.addAttribute("danhSachMon", danhSachMon);
        return "web/tra";
    }
    @GetMapping("/thucdongiaohang")
    public String thucdongiaohang(){
        return "web/thucdongiaohang";
    }
    @GetMapping("/tintuc")
    public String tintuc(){
        return "web/tintuc";
    }
    @GetMapping("/nguongoc")
    public String nguongoc(){
        return "web/nguongoc";
    }
    @GetMapping("/dichvu")
    public String dichvu(){
        return "web/dichvu";
    }
    @GetMapping("/nghenghiep")
    public String nghenghiep(){
        return "web/nghenghiep";
    }
    @GetMapping("/vechungtoi")
    public String vechungtoi(){
        return "web/vechungtoi";
    }

    @GetMapping("/datdouong")
    public String showFlashSale(Model model, Principal principal) {
        if (principal != null) {
            model.addAttribute("tenNguoiDung", principal.getName());
        }

        Map<String, List<ProductResponse>> categorizedMenu = new LinkedHashMap<>();
        categorizedMenu.put("Cà phê phin", productService.findAllByLoaiMon("Cà phê phin"));
        categorizedMenu.put("PhinDi", productService.findAllByLoaiMon("PhinDi"));
        categorizedMenu.put("Trà", productService.findAllByLoaiMon("Trà"));
        categorizedMenu.put("Freeze",productService.findAllByLoaiMon("Freeze"));
        categorizedMenu.put("Bánh Ngọt",productService.findAllByLoaiMon("Bánh Ngọt"));
        categorizedMenu.put("Sản phẩm cà phê", productService.findAllByLoaiMon("Sản phẩm cà phê"));
        model.addAttribute("menuMap", categorizedMenu);
        return "web/datdouong";
    }
}