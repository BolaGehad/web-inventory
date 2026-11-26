package com.apex.inventory.catalogue;

import com.apex.inventory.branch.Branch;
import com.apex.inventory.branch.BranchService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CatalogueService {
    private final CatalogueRepository repository;
    private final BranchService branches;
    public CatalogueService(CatalogueRepository repository, BranchService branches) { this.repository=repository; this.branches=branches; }

    @Transactional(readOnly=true) public List<Category> categories() { return repository.categories(); }
    @Transactional public Category createCategory(CatalogueRequests.CreateCategory request) {
        if(request==null) throw new IllegalArgumentException("Category request is required");
        try { return repository.createCategory(UUID.randomUUID(),CatalogueRules.name(request.name(),"Category name",120),CatalogueRules.optionalText(request.description(),4000)); }
        catch(DataIntegrityViolationException ex) { throw new CatalogueConflictException("A category with this name already exists",ex); }
    }
    @Transactional public Category updateCategory(UUID id,CatalogueRequests.UpdateCategory request) {
        Category current=repository.category(id).orElseThrow(()->new CatalogueNotFoundException("Category",id));
        if(request==null || (request.name()==null && request.description()==null)) throw new IllegalArgumentException("At least one category field must be provided");
        String name=request.name()==null?current.name():CatalogueRules.name(request.name(),"Category name",120);
        String description=request.description()==null?current.description():CatalogueRules.optionalText(request.description(),4000);
        try { return repository.updateCategory(id,name,description); } catch(DataIntegrityViolationException ex) { throw new CatalogueConflictException("A category with this name already exists",ex); }
    }
    @Transactional(readOnly=true) public List<Product> products(UUID actor,boolean admin,UUID branchId,String search,boolean includeInactive) {
        Branch branch=branches.requireActiveBranch(actor,admin,branchId);
        String query=search==null||search.isBlank()?null:search.trim();
        if(query!=null && query.length()>120) throw new IllegalArgumentException("Search query must be at most 120 characters");
        return repository.products(branch.id(),query,includeInactive);
    }
    @Transactional(readOnly=true) public Product product(UUID actor,boolean admin,UUID branchId,UUID productId) {
        Branch branch=branches.requireActiveBranch(actor,admin,branchId);
        return repository.product(productId,branch.id()).orElseThrow(()->new CatalogueNotFoundException("Product",productId));
    }
    @Transactional public Product createProduct(UUID actor,boolean admin,UUID branchId,CatalogueRequests.CreateProduct request) {
        if(request==null) throw new IllegalArgumentException("Product request is required");
        UUID categoryId=CatalogueRules.id(request.categoryId(),"Category"); repository.requireCategory(categoryId);
        UUID targetBranch=branchId==null?null:branches.requireActiveBranch(actor,admin,branchId).id();
        try { return repository.createProduct(UUID.randomUUID(),categoryId,CatalogueRules.sku(request.sku()),CatalogueRules.name(request.name(),"Product name",180),CatalogueRules.optionalText(request.description(),4000),CatalogueRules.price(request.unitPrice()),CatalogueRules.minimumQuantity(request.minimumQuantity()),targetBranch); }
        catch(DataIntegrityViolationException ex) { throw new CatalogueConflictException("A product with this SKU already exists",ex); }
    }
    @Transactional public Product updateProduct(UUID actor,boolean admin,UUID branchId,UUID id,CatalogueRequests.UpdateProduct request) {
        if(request==null || request.categoryId()==null || request.sku()==null || request.name()==null || request.unitPrice()==null) throw new IllegalArgumentException("Category, SKU, name, and unit price are required for product update");
        Branch branch=branches.requireActiveBranch(actor,admin,branchId); repository.ensureProduct(id); repository.requireCategory(request.categoryId());
        try { return repository.updateProduct(id,request.categoryId(),CatalogueRules.sku(request.sku()),CatalogueRules.name(request.name(),"Product name",180),CatalogueRules.optionalText(request.description(),4000),CatalogueRules.price(request.unitPrice()),request.active(),CatalogueRules.minimumQuantity(request.minimumQuantity()),branch.id()); }
        catch(DataIntegrityViolationException ex) { throw new CatalogueConflictException("A product with this SKU already exists",ex); }
    }
}
