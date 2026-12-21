package com.insurance.application.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.Views.ProductView;
import com.insurance.application.repository.InsuranceProductRepository;
import com.insurance.application.service.ProductService;

@Service
public class ProductServiceImpl implements ProductService {

    private final InsuranceProductRepository products;

    public ProductServiceImpl(InsuranceProductRepository products) {
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductView> listActive() {
        return products.findByActiveTrueOrderByName().stream().map(Mappers::product).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductView> listAll() {
        return products.findAllByOrderByName().stream().map(Mappers::product).toList();
    }
}
