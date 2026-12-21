package com.insurance.application.service;

import java.util.List;

import com.insurance.application.dto.Views.ProductView;

/** Read access to the insurance product catalogue (loaded by an administrator on the Master Data page). */
public interface ProductService {

    /** Products customers can currently be issued. */
    List<ProductView> listActive();

    /** The whole catalogue, including withdrawn products. */
    List<ProductView> listAll();
}
