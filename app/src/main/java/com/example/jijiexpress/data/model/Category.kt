package com.example.jijiexpress.data.model

import com.example.jijiexpress.R

data class Category(
    val title: String,
    val iconRes: Int // drawable resource ID
)

val categories = listOf(
    Category("Trending", R.drawable.ic_trending),
    Category("Vehicles", R.drawable.ic_car),
    Category("Property", R.drawable.search),
    Category("Phones & Tablets", R.drawable.ic_phones),
    Category("Electronics", R.drawable.ic_electronics),
    Category("Home", R.drawable.ic_furniture),
    Category("Beauty&fashion ", R.drawable.ic_beauty),
    Category("Babies & Kids", R.drawable.ic_kids)
)
