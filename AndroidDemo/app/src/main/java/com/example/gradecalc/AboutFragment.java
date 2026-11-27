package com.example.gradecalc;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Fragment 演示：一个可以「热插拔」到 Activity 里的 UI 片段。
 *
 * 前端类比：
 * <ul>
 *  <li> Fragment ≈ Vue 的一个组件 / 小程序的一个自定义组件，但它不能单独存在，必须被挂在某个 Activity（≈ 页面）里的容器（FrameLayout，≈ <div id="app">）中。</li>
 *  <li> onCreateView()  ≈ 组件的 render/template：inflate 出自己的 XML 并 return 根 View。</li>
 *  <li> onViewCreated() ≈ mounted()：这时候 View 已经存在，可以 findViewById 绑事件。</li>
 *  <li> getArguments()  ≈ props：通过 newInstance(Bundle) 传进来。</li>
 *  <li> popBackStack()  ≈ router.back()。</li>
 * </ul>
 *
 * 与 Activity 生命周期的差别：Fragment 多了 onAttach / onCreateView / onViewCreated /
 * onDestroyView / onDetach，因为它「寄生」在 Activity 上。
 */
public class AboutFragment extends Fragment {

    public static final String TAG = "about_fragment";
    private static final String ARG_TITLE = "arg_title";

    /** 官方推荐用静态工厂方法传参，而不是自己写构造函数（系统重建时只会调无参构造）。 */
    public static AboutFragment newInstance(String title) {
        AboutFragment fragment = new AboutFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // 第三个参数 false：不要把 root 挂到 container 上，交给 FragmentManager 去挂
        return inflater.inflate(R.layout.fragment_about, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 注意：Fragment 里 findViewById 要用 view.findViewById，不能直接 findViewById
        TextView title = view.findViewById(R.id.textAboutTitle);
        Bundle args = getArguments();
        if (args != null) {
            title.setText(args.getString(ARG_TITLE));
        }

        view.findViewById(R.id.btnCloseFragment).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
    }
}
