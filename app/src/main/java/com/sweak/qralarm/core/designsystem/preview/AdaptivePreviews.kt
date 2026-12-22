package com.sweak.qralarm.core.designsystem.preview

import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Phone portrait", device = "spec:width=411dp,height=891dp")
@Preview(name = "Phone landscape", device = "spec:width=891dp,height=411dp")
@Preview(name = "Foldable unfolded", device = "spec:width=673dp,height=841dp")
@Preview(name = "Tablet landscape", device = "spec:width=1280dp,height=800dp")
annotation class AdaptivePreviews
