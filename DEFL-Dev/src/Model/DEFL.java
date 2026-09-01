package Model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;
import java.util.StringTokenizer;


public class DEFL {
	public String inputTrainFile = null;
	public String inputValidFile = null;
	public String inputTestFile = null;
	public String separator = null;
	
	public ArrayList<Quadrup> trainData = new ArrayList<Quadrup>();
	public ArrayList<Quadrup> validData = new ArrayList<Quadrup>();
	public ArrayList<Quadrup> testData = new ArrayList<Quadrup>();
	
	public int uNum = 0;
	public int sNum = 0;
	public int tNum = 0;

	public double max_Num = 0;
	public double min_Num = 0;
	public double nor_pNum = 0;
	public double max_nor_Num = 0;
	public double min_nor_Num = 0;
	
	public int trainDataNum = 0;
	public int validDataNum = 0;
	public int testDataNum = 0;
	
	public double alpha = 5.0E-4;
	public double lambda = alpha;
	
	public double eta = 1.0E-4;
	
	public double QP = 1.5;
	public double QD = 5;
	
	public double beta = 0.7;
	public double gama = 0.5;
	
	public double[][] U;
	public double[][] S;
	public double[][] T;
	
	public double[]	A;
	public double[] B;
	public double[] C;

	public double[] everyRoundRMSE;
	public double[] everyRoundMAE;
	public double[] everyRoundR2;
	
	public int trainingRound =1000;
	public int convergenceRound = trainingRound;
	
	public boolean flagRMSE = false;
	public boolean flagMAE = false; 
	public boolean flagR2 = false;
	
	public double minRMSE = 100;
	public double minMAE = 100;
	public double minR2 = -100;
	
	public int minRMSERound = 0;
	public int minMAERound = 0;
	public int minR2Round = 0;
	
	public int delayCount = 10;

	public DEFL(String inputTrainFile, String inputValidFile, String inputTestFile, String separator) 
	{
		this.inputTrainFile = inputTrainFile;
		this.inputValidFile = inputValidFile;
		this.inputTestFile = inputTestFile;
		this.separator = separator;
	}

	public void initData(String inputFile,ArrayList<Quadrup> data, int T)throws IOException
	{
		File input = new File(inputFile);
		BufferedReader in = new BufferedReader(new FileReader(input));
		String inTemp;

		while((inTemp = in.readLine()) != null ) {
			StringTokenizer st = new StringTokenizer(inTemp,separator);

			String iTemp = null;
			if(st.hasMoreTokens())
				iTemp = st.nextToken();
			
			String jTemp = null;
			if(st.hasMoreTokens())
				jTemp = st.nextToken();
			
			String kTemp = null;
			if(st.hasMoreTokens())
				kTemp = st.nextToken();
			
			String tValueTemp = null;
			if(st.hasMoreTokens())
				tValueTemp = st.nextToken();
			
			
			int uID = Integer.valueOf(iTemp); 
			
			int sID = Integer.valueOf(jTemp);
			
			double t = Double.valueOf(kTemp);
			int tID = (int) t;
			
			double Value = Double.valueOf(tValueTemp);

			this.uNum = (this.uNum > uID) ? this.uNum : uID;
			this.sNum = (this.sNum > sID) ? this.sNum : sID;
			this.tNum = (this.tNum > tID) ? this.tNum : tID;

			this.max_Num = (this.max_Num > Value) ? this.max_Num : Value;
			this.min_Num = (this.min_Num < Value) ? this.min_Num : Value;	
			
			if(T==0) {
				this.trainDataNum++;
			}
			else {
				if(T==1) {
					this.validDataNum++;
				}
				else {
					this.testDataNum++;
				}
			}

			this.nor_pNum = Math.log(Value+1);

			this.max_nor_Num = (this.max_nor_Num > this.nor_pNum) ? this.max_nor_Num : this.nor_pNum;
			this.min_nor_Num = (this.min_nor_Num < this.nor_pNum) ? this.min_nor_Num : this.nor_pNum;
			
			Quadrup qtemp = new Quadrup();
			qtemp.uID = uID;
			qtemp.sID = sID;
			qtemp.tID = tID;

			qtemp.value = this.nor_pNum;

			data.add(qtemp);
		}
		
		in.close();
	}

	public double randMax = 0.5;
	public double randMin = 4.9E-324;
	public void initUST(int rank)
	{
		U = new double[this.uNum+1][rank+1]; 
		S = new double[this.sNum+1][rank+1];
		T = new double[this.tNum+1][rank+1];
		
		Random randomu = new Random();
		for(int i=1; i<=uNum;i++) 
		{
			for(int j=1; j<=rank; j++) 
			{
				U[i][j] = randMin + randomu.nextDouble() * (randMax - randMin);
			}
		}
		
		Random randoms = new Random();
		for(int i=1; i<=sNum; i++) 
		{
			for(int j=1; j<=rank; j++) 
			{
				S[i][j] = randMin + randoms.nextDouble() * (randMax - randMin);
			}
		}
		
		Random randomt = new Random();
		for(int i=1; i<=tNum; i++)
		{
			for(int j=1; j<=rank; j++)
			{
				T[i][j] = randMin + randomt.nextDouble() * (randMax - randMin);
			}
		}
	}

	public double biasMax = randMax;
	public double biasMin = 4.9E-324;
	
	public void initBias(int rank) 
	{
		A = new double[this.uNum+1];
		B = new double[this.sNum+1];
		C = new double[this.tNum+1];

		Random randoma = new Random(System.currentTimeMillis());
		for(int i=1; i<=uNum;i++)
		{
			A[i] = biasMin + randoma.nextDouble() * (biasMax - biasMin);
		}

		Random randomb = new Random(System.currentTimeMillis());
		for(int j=1; j<=sNum;j++)
		{
			B[j] = biasMin + randomb.nextDouble() * (biasMax - biasMin);	
		}

		Random randomc = new Random();
		for(int k=1; k<=tNum; k++) 
		{
			C[k] = biasMin + randomc.nextDouble() * (biasMax - biasMin);
		}
				
	}

	public double global_miu_valid = 0;
	public double global_miu_test = 0;
	
	public void compute_ave() 
	{
		double miu_valid = 0;
		for(Quadrup valid : validData) 
		{
			miu_valid += valid.value;
		}
		this.global_miu_valid = miu_valid / validDataNum; 

		double miu_test = 0;
		for(Quadrup test : testData) 
		{
			miu_test += test.value;
		}
		this.global_miu_test = miu_test / testDataNum;
	}

	public double [] u_vec;
	public double [] s_vec;
	public double [] t_vec;
	
	public double[][] U_update_RMSE;
	public double[][] S_update_RMSE;
	public double[][] T_update_RMSE;
	public double[]	A_update_RMSE; 
	public double[] B_update_RMSE;
	public double[] C_update_RMSE;
	
	public double[][] U_update_MAE;
	public double[][] S_update_MAE;
	public double[][] T_update_MAE;
	public double[]	A_update_MAE; 
	public double[] B_update_MAE;
	public double[] C_update_MAE;
	
	public double[][] U_update_R2;
	public double[][] S_update_R2;
	public double[][] T_update_R2;
	public double[]	A_update_R2; 
	public double[] B_update_R2;
	public double[] C_update_R2;
	
	public double[] PID_P_err;
	public double[] PID_I_err;
	public double[] PID_D_err;
	
	public void train(int rank) 
	{
		double starttime = System.currentTimeMillis();
		
		u_vec = new double[rank+1]; 
		s_vec = new double[rank+1]; 
		t_vec = new double[rank+1]; 
		
		U_update_RMSE = new double[this.uNum+1][rank+1];
		S_update_RMSE = new double[this.sNum+1][rank+1];
		T_update_RMSE = new double[this.tNum+1][rank+1];
		A_update_RMSE = new double[this.uNum+1];
		B_update_RMSE = new double[this.sNum+1];
		C_update_RMSE = new double[this.tNum+1];
		
		U_update_MAE = new double[this.uNum+1][rank+1];
		S_update_MAE = new double[this.sNum+1][rank+1];
		T_update_MAE = new double[this.tNum+1][rank+1];
		A_update_MAE = new double[this.uNum+1];
		B_update_MAE = new double[this.sNum+1];
		C_update_MAE = new double[this.tNum+1];
		
		U_update_R2 = new double [this.uNum+1][rank+1];
		S_update_R2 = new double[this.sNum+1][rank+1];
		T_update_R2 = new double[this.tNum+1][rank+1];
		A_update_R2 = new double[this.uNum+1];
		B_update_R2 = new double[this.sNum+1];
		C_update_R2 = new double[this.tNum+1];
		
		PID_P_err = new double[trainDataNum+1];
		PID_I_err = new double[trainDataNum+1];
		PID_D_err = new double[trainDataNum+1];
		
		everyRoundRMSE = new double[trainingRound+1];
		
		everyRoundMAE = new double[trainingRound+1];
		
		everyRoundR2 = new double[trainingRound+1];
		
		minRMSE = 100;
		minMAE =100;  
		minR2 = -100;
		
		minRMSERound = 0;
		minMAERound = 0; 
		minR2Round = 0;
		
		double RMSEUp_init = 0; 
		double MAEUp_init = 0;
		
		double R2Up_init = 0;
		double R2Down_init = 0;
		
		for(Quadrup valid : validData) 
		{
			double ytemp = 0;
			for(int yr=1; yr<=rank; yr++) 
			{
				ytemp += U[valid.uID][yr] * S[valid.sID][yr] * T[valid.tID][yr];
			}
			
			ytemp += A[valid.uID] + B[valid.sID] + C[valid.tID];
			
			RMSEUp_init += Math.pow(valid.value - ytemp, 2);
			MAEUp_init += Math.abs(valid.value - ytemp);
			
			R2Up_init += Math.pow(valid.value - ytemp, 2);
			R2Down_init += Math.pow(valid.value - this.global_miu_valid, 2);
		}
		
		double RMSE_init = Math.sqrt(RMSEUp_init / validDataNum);
		double MAE_init = MAEUp_init / validDataNum;			
		
		double R2_init = 1 - ( (R2Up_init) / (R2Down_init) );
		
		System.out.println("\nRMSE: " + RMSE_init 
				+ ", MAE: " + MAE_init
				+ ", R2: " + R2_init);

		for(int tr=1; tr<=trainingRound; tr++)
		{
			double starttime1 = System.currentTimeMillis();
			
			int Sample_Count = 0;

			for(Quadrup temp : trainData) 
			{
				Sample_Count++;
				
				double m_vir = 0;
				double err = 0;
				double m_real = 0;
				
				m_real = temp.value;
				
				double PID_err = 0;
				
				for(int r=1; r<=rank; r++ ) 
				{
					m_vir += U[temp.uID][r] * S[temp.sID][r] * T[temp.tID][r];
					
					u_vec[r] = U[temp.uID][r];
					s_vec[r] = S[temp.sID][r];
					t_vec[r] = T[temp.tID][r];
				}
				
				m_vir += A[temp.uID] + B[temp.sID] + C[temp.tID];
				
				err = m_real - m_vir;
				
				PID_D_err[Sample_Count] = err - PID_P_err[Sample_Count];
				
				PID_I_err[Sample_Count] = beta*PID_I_err[Sample_Count] + gama*err;
				
				PID_P_err[Sample_Count] = err;
				
				PID_err = QP*PID_P_err[Sample_Count] + (PID_I_err[Sample_Count]) + QD*PID_D_err[Sample_Count];
				
				for(int r_u=1; r_u<=rank; r_u++) 
				{
					U[temp.uID][r_u] = u_vec[r_u]*(1-eta*this.lambda) + eta*PID_err*s_vec[r_u]*t_vec[r_u];  
					
					S[temp.sID][r_u] = s_vec[r_u]*(1-eta*this.lambda) + eta*PID_err*u_vec[r_u]*t_vec[r_u];
					
					T[temp.tID][r_u] = t_vec[r_u]*(1-eta*this.lambda) + eta*PID_err*u_vec[r_u]*s_vec[r_u];
				}

				A[temp.uID] = A[temp.uID] * (1-eta*this.alpha) + eta*PID_err;
				
				B[temp.sID] = B[temp.sID] * (1-eta*this.alpha) + eta*PID_err;
				
				C[temp.tID] = C[temp.tID] * (1-eta*this.alpha) + eta*PID_err;
			}

			
			double RMSEUp = 0; 
			double MAEUp = 0;
			
			double R2Up = 0;
			double R2Down = 0;
			
			for(Quadrup valid : validData) 
			{
				double ytemp = 0;
				for(int yr=1; yr<=rank; yr++) 
				{
					ytemp += U[valid.uID][yr] * S[valid.sID][yr] * T[valid.tID][yr];
				}
				
				ytemp += A[valid.uID] + B[valid.sID] + C[valid.tID];
				
				RMSEUp += Math.pow(valid.value - ytemp, 2);
				MAEUp += Math.abs(valid.value - ytemp);
				
				R2Up += Math.pow(valid.value - ytemp, 2);
				R2Down += Math.pow(valid.value - this.global_miu_valid, 2);
			}
			
			everyRoundRMSE[tr] = Math.sqrt(RMSEUp/validDataNum);
			everyRoundMAE[tr] = MAEUp / validDataNum;
			everyRoundR2[tr] = 1 - ( (R2Up) / (R2Down) );
			
			System.out.println("\n" + tr + ": " + everyRoundRMSE[tr]
					+ ", " + everyRoundMAE[tr]+ ", " + everyRoundR2[tr]);

			if((Math.abs(everyRoundRMSE[tr]-minRMSE)>=0.0001) && (everyRoundRMSE[tr]<minRMSE))
			{
				minRMSE = everyRoundRMSE[tr];
				minRMSERound = tr;
				
				for(int i=1; i<=uNum; i++) 
				{
					A_update_RMSE[i] = A[i];
					for(int r=1; r<=rank; r++) 
					{
						U_update_RMSE[i][r] = U[i][r];
					}
				}
				for(int j=1; j<=sNum; j++) 
				{
					B_update_RMSE[j] = B[j];
					for(int r=1; r<=rank; r++) 
					{
						S_update_RMSE[j][r] = S[j][r];
					}
				}
				for(int k=1; k<=tNum; k++) 
				{
					C_update_RMSE[k] = C[k];
					for(int r=1; r<=rank; r++) 
					{
						T_update_RMSE[k][r] = T[k][r];
					}
				}
				
			}
			else
			{
				if((tr - minRMSERound) >= delayCount) 
				{
					flagRMSE = true;
					if(flagMAE && flagR2) 
					{
						convergenceRound = tr;
						break;
					}
				}
			} 

			if((Math.abs(everyRoundMAE[tr]-minMAE)>=0.0001) && (everyRoundMAE[tr] < minMAE))
			{
				minMAE = everyRoundMAE[tr];
				minMAERound = tr;
				
				for(int i=1; i<=uNum; i++) 
				{
					A_update_MAE[i] = A[i];
					for(int r=1; r<=rank; r++) 
					{
						U_update_MAE[i][r] = U[i][r];
					}
				}
				for(int j=1; j<=sNum; j++) 
				{
					B_update_MAE[j] = B[j];
					for(int r=1; r<=rank; r++) 
					{
						S_update_MAE[j][r] = S[j][r];
					}
				}
				for(int k=1; k<=tNum; k++) 
				{
					C_update_MAE[k] = C[k];
					for(int r=1; r<=rank; r++) 
					{
						T_update_MAE[k][r] = T[k][r];
					}
				}
			}
			else
			{
				if((tr - minMAERound) >= delayCount) 
				{
					flagMAE = true;
					if(flagRMSE && flagR2)
					{
						convergenceRound = tr;
						break;
					}
				}
			}

			if((Math.abs(minR2-everyRoundR2[tr])>=0.0001) && (everyRoundR2[tr] > minR2))
			{
				minR2 = everyRoundR2[tr];
				minR2Round = tr;
				
				for(int i=1; i<=uNum; i++) 
				{
					A_update_R2[i] = A[i];
					for(int r=1; r<=rank; r++) 
					{
						U_update_R2[i][r] = U[i][r];
					}
				}
				for(int j=1; j<=sNum; j++) 
				{
					B_update_R2[j] = B[j];
					for(int r=1; r<=rank; r++) 
					{
						S_update_R2[j][r] = S[j][r];
					}
				}
				for(int k=1; k<=tNum; k++) 
				{
					C_update_R2[k] = C[k];
					for(int r=1; r<=rank; r++) 
					{
						T_update_R2[k][r] = T[k][r];
					}
				}
			}
			else
			{
				if((tr - minR2Round) >= delayCount) 
				{
					flagR2 = true;
					if(flagRMSE && flagMAE)
					{
						convergenceRound = tr;
						break;
					}
				}
			}

			System.out.println("\n" + minRMSE + ", " + minRMSERound);
			System.out.println(minMAE + ", " + minMAERound);
			System.out.println(minR2 + ", " + minR2Round);
			
			double endtime1 = System.currentTimeMillis();
			System.out.println((endtime1-starttime1)/1000 + "Seconds");
			
		}
		
		System.out.println("\n" + convergenceRound);
		System.out.println(minRMSE + ", " + minRMSERound);
		System.out.println(minMAE + ", " + minMAERound);
		System.out.println(minR2 + ", " + minR2Round);

		double RMSEUp_final = 0; 
		double MAEUp_final = 0;
		
		double R2Up_final = 0;
		double R2Down_final = 0;
		
		for (Quadrup test: testData)
		{
			double ytemp_RMSE = 0;
			double ytemp_MAE = 0;
			double ytemp_R2 = 0;
			
			for(int yr=1; yr<=rank; yr++)
			{
				ytemp_RMSE += U_update_RMSE[test.uID][yr] * S_update_RMSE[test.sID][yr] * T_update_RMSE[test.tID][yr]; 
				ytemp_MAE += U_update_MAE[test.uID][yr] * S_update_MAE[test.sID][yr] * T_update_MAE[test.tID][yr]; 
				ytemp_R2 += U_update_R2[test.uID][yr] * S_update_R2[test.sID][yr] * T_update_R2[test.tID][yr];
			}
			
			ytemp_RMSE += A_update_RMSE[test.uID] + B_update_RMSE[test.sID] + C_update_RMSE[test.tID];
			ytemp_MAE += A_update_MAE[test.uID] + B_update_MAE[test.sID] + C_update_MAE[test.tID]; 
			ytemp_R2 += A_update_R2[test.uID] + B_update_R2[test.sID] + C_update_R2[test.tID];
			
			RMSEUp_final += Math.pow(test.value - ytemp_RMSE, 2);
			MAEUp_final += Math.abs(test.value - ytemp_MAE);	
			
			R2Up_final += Math.pow(test.value - ytemp_R2, 2);
			R2Down_final += Math.pow(test.value - this.global_miu_test, 2);
		}
		
		double RMSE_final = Math.sqrt(RMSEUp_final / testDataNum);
		double MAE_final = MAEUp_final / testDataNum;
		double R2_final = 1 - (R2Up_final / R2Down_final);
		
		System.out.println("\nFinal RMSE: " + RMSE_final + ", Round: " + minRMSERound);
		System.out.println("Final MAE: " + MAE_final + ", Round: " + minMAERound);
		System.out.println("Final R2: " + R2_final + ", Round: " + minR2Round);

		double endtime = System.currentTimeMillis();
		System.out.println("Training Time: " + (endtime-starttime)/1000 + " Seconds\n");
		
	}	

	public static void main(String[] args)throws NumberFormatException,IOException,InterruptedException {

		System.out.println("************************************");
		double all_start = System.currentTimeMillis();
		
		DEFL svd1 = new DEFL
				(
						"./Samples/Training.txt",
						"./Samples/Validation.txt",
						"./Samples/Testing.txt",
		                ":"
		        );
		
		try {
			svd1.initData(svd1.inputTrainFile,svd1.trainData, 0);
			svd1.initData(svd1.inputValidFile,svd1.validData, 1);
			svd1.initData(svd1.inputTestFile,svd1.testData, 2);
			
			int r = 20;
			svd1.initUST(r);
			svd1.initBias(r);
			svd1.compute_ave();
			
			svd1.train(r);
		
		} catch(IOException e) {
			e.printStackTrace();		
		}

		double all_end = System.currentTimeMillis();
		System.out.println("Total Time: "+ (all_end-all_start)/1000 + " Seconds");
		System.out.println("************************************");
	}
}
