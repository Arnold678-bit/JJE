//package com.example.jijiexpress.ui.adapter
//
//import android.view.LayoutInflater
//import android.view.ViewGroup
//import androidx.recyclerview.widget.DiffUtil
//import androidx.recyclerview.widget.ListAdapter
//import androidx.recyclerview.widget.RecyclerView
//import com.bumptech.glide.Glide
//import com.example.jijiexpress.data.model.Product
//import com.example.jijiexpress.databinding.ItemProductBinding
//
//class ProductAdapter(
//    private val onItemClick: (String) -> Unit
//) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(ProductDiffCallback()) {
//
//    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
//        val binding = ItemProductBinding.inflate(
//            LayoutInflater.from(parent.context),
//            parent,
//            false
//        )
//        return ProductViewHolder(binding)
//    }
//
//    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
//        val product = getItem(position)
//        holder.bind(product)
//    }
//
//    inner class ProductViewHolder(
//        private val binding: ItemProductBinding
//    ) : RecyclerView.ViewHolder(binding.root) {
//
//        fun bind(product: Product) {
//            binding.apply {
//                textProductName.text = product.name
//                textProductDescription.text = product.description
//                textProductPrice.text = "KSH ${String.format("%.2f", product.price)}"
//
//                // Load product image using Glide
//                Glide.with(imageProduct.context)
//                    .load(product.imageUrl)
//                    .centerCrop()
//                    .into(imageProduct)
//
//                root.setOnClickListener {
//                    onItemClick(product.id)
//                }
//            }
//        }
//    }
//
//    private class ProductDiffCallback : DiffUtil.ItemCallback<Product>() {
//        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
//            return oldItem.id == newItem.id
//        }
//
//        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
//            return oldItem == newItem
//        }
//    }
//}