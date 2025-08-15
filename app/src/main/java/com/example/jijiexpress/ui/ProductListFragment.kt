//package com.example.jijiexpress.ui
//
//import android.os.Bundle
//import android.util.Log
//import android.view.LayoutInflater
//import android.view.View
//import android.view.ViewGroup
//import androidx.fragment.app.Fragment
//import androidx.navigation.fragment.findNavController
//import androidx.recyclerview.widget.LinearLayoutManager
//import com.example.jijiexpress.data.services.FirebaseService
//import com.example.jijiexpress.data.model.Product
//import com.example.jijiexpress.ui.adapter.ProductAdapter
//import com.example.jijiexpress.databinding.FragmentProductListBinding
//import com.google.firebase.database.DataSnapshot
//import com.google.firebase.database.DatabaseError
//import com.google.firebase.database.ValueEventListener
//
//class ProductListFragment : Fragment() {
//    private var _binding: FragmentProductListBinding? = null
//    private val binding get() = _binding!!
//    private lateinit var adapter: ProductAdapter
//
//    override fun onCreateView(
//        inflater: LayoutInflater,
//        container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentProductListBinding.inflate(inflater, container, false)
//        return binding.root
//    }
//
//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        setupRecyclerView()
//        loadProducts()
//    }
//
//    private fun setupRecyclerView() {
//        adapter = ProductAdapter { productId ->
//            // Navigate to payment fragment
//            val action = ProductListFragmentDirections.actionProductListFragmentToPaymentFragment(productId)
//            findNavController().navigate(action)
//        }
//
//        binding.recyclerView.apply {
//            layoutManager = LinearLayoutManager(context)
//            adapter = this@ProductListFragment.adapter
//        }
//    }
//
//    private fun loadProducts() {
//        FirebaseService.database.reference.child("products")
//            .addValueEventListener(object : ValueEventListener {
//                override fun onDataChange(snapshot: DataSnapshot) {
//                    val productList = snapshot.children.mapNotNull { dataSnapshot ->
//                        dataSnapshot.getValue(Product::class.java)?.copy(id = dataSnapshot.key ?: "")
//                    }
//                    adapter.submitList(productList)
//                }
//
//                override fun onCancelled(error: DatabaseError) {
//                    Log.e("ProductListFragment", "Database error: ${error.message}")
//                    // You can also show a toast or snackbar to the user
//                    // Toast.makeText(context, "Failed to load products", Toast.LENGTH_SHORT).show()
//                }
//            })
//    }
//
//    override fun onDestroyView() {
//        super.onDestroyView()
//        _binding = null
//    }
//}